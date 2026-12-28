import { Component, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ActivatedRoute } from '@angular/router';
import { TranslatePipe, TranslateService } from '@ngx-translate/core';
import { MessageService } from 'primeng/api';
import { Button } from 'primeng/button';
import { DialogService } from 'primeng/dynamicdialog';
import { Skeleton } from 'primeng/skeleton';
import { TableModule } from 'primeng/table';
import { Tag } from 'primeng/tag';
import { catchError, debounceTime, EMPTY, merge, retry, Subject, switchMap } from 'rxjs';
import { EmptyStateComponent } from 'app/core/components/empty-state/empty-state.component';
import { AccountService } from 'app/core/api/services/account.service';
import { FORM_DIALOG_CONFIG } from 'app/core/utils/constants/dialog';
import { MAX_RETRY_ATTEMPTS, RETRY_DELAY_MS } from 'app/core/utils/constants/retry';
import {
  ProjectMemberResponse,
  ProjectResponse,
  TaskResponse,
  WorkflowStateResponse,
} from 'app/modules/taskdule/api/generated';
import { ProjectMemberService } from 'app/modules/taskdule/api/services/project-member.service';
import { TaskService } from 'app/modules/taskdule/api/services/task.service';
import { WorkflowService } from 'app/modules/taskdule/api/services/workflow.service';
import { NO_TASK_CRITERIA, TaskCriteria } from 'app/modules/taskdule/api/task-criteria';
import { TaskAssigneeComponent } from 'app/modules/taskdule/pages/task-assignee/task-assignee.component';
import { TaskFiltersComponent } from 'app/modules/taskdule/pages/task-filters/task-filters.component';
import {
  TaskFormComponent,
  TaskFormConfig,
} from 'app/modules/taskdule/pages/task-form/task-form.component';
import { TaskPriorityComponent } from 'app/modules/taskdule/pages/task-priority/task-priority.component';
import { currentUserFirst } from 'app/modules/taskdule/utils/functions/people.utils';

const SKELETON_ROWS = 8;
const FILTER_DEBOUNCE_MS = 200;

@Component({
  selector: 'app-task-list',
  imports: [
    TranslatePipe,
    Button,
    Skeleton,
    TableModule,
    Tag,
    EmptyStateComponent,
    TaskAssigneeComponent,
    TaskFiltersComponent,
    TaskPriorityComponent,
  ],
  templateUrl: './task-list.component.html',
  host: { class: 'flex h-full flex-col gap-6' },
})
export class TaskListComponent {
  private readonly dialogService = inject(DialogService);
  private readonly translateService = inject(TranslateService);
  private readonly messageService = inject(MessageService);
  private readonly accountService = inject(AccountService);
  private readonly taskService = inject(TaskService);
  private readonly workflowService = inject(WorkflowService);
  private readonly projectMemberService = inject(ProjectMemberService);

  private readonly project: ProjectResponse = inject(ActivatedRoute).snapshot.data['project'];
  protected readonly skeletonRows = Array.from({ length: SKELETON_ROWS }, (_, index) => index);
  protected readonly noCriteria = NO_TASK_CRITERIA;

  protected readonly loading = signal(true);
  protected readonly tasks = signal<TaskResponse[]>([]);
  protected readonly total = signal<number | undefined>(undefined);
  protected readonly states = signal<WorkflowStateResponse[]>([]);
  private readonly members = signal<ProjectMemberResponse[]>([]);
  protected readonly criteria = signal(NO_TASK_CRITERIA);
  private readonly filterSubject = new Subject<void>();
  private readonly reloadSubject = new Subject<void>();

  protected readonly showSkeleton = computed(() => this.loading() && this.total() === undefined);
  protected readonly isProjectEmpty = computed(() => !this.showSkeleton() && !this.total());
  protected readonly people = computed(() =>
    currentUserFirst(this.members(), this.accountService.account()),
  );
  protected readonly countKey = computed(() => {
    const count = this.tasks().length < (this.total() ?? 0) ? 'filtered-count' : 'count';
    return `modules.taskdule.pages.task-list.${count}.${this.total() === 1 ? 'one' : 'other'}`;
  });

  constructor() {
    merge(this.filterSubject.pipe(debounceTime(FILTER_DEBOUNCE_MS)), this.reloadSubject)
      .pipe(
        switchMap(() => this.loadTasks()),
        takeUntilDestroyed(),
      )
      .subscribe(({ tasks, total }) => {
        this.tasks.set(tasks);
        this.total.set(total);
        this.loading.set(false);
      });

    this.reloadSubject.next();
    this.loadStates();
    this.loadMembers();
  }

  protected onAddClick() {
    this.dialogService
      .open<TaskFormComponent, TaskFormConfig>(TaskFormComponent, {
        ...FORM_DIALOG_CONFIG,
        width: '40rem',
        data: { project: this.project },
      })
      ?.onClose.subscribe((task: TaskResponse | undefined) => {
        if (task) {
          this.messageService.add({
            severity: 'success',
            detail: this.translateService.instant(
              'modules.taskdule.pages.task-list.creation-message',
            ),
          });
          this.reloadSubject.next();
        }
      });
  }

  protected onCriteriaChange(criteria: TaskCriteria) {
    this.criteria.set(criteria);
    this.filterSubject.next();
  }

  private loadStates() {
    this.workflowService
      .getWorkflow(this.project.id)
      .pipe(retry({ count: MAX_RETRY_ATTEMPTS, delay: RETRY_DELAY_MS }), takeUntilDestroyed())
      .subscribe(({ states }) => this.states.set(states));
  }

  private loadMembers() {
    this.projectMemberService
      .getMembers(this.project.id)
      .pipe(retry({ count: MAX_RETRY_ATTEMPTS, delay: RETRY_DELAY_MS }), takeUntilDestroyed())
      .subscribe((members) => this.members.set(members));
  }

  private loadTasks() {
    this.loading.set(true);

    return this.taskService.getTasks(this.project.id, this.criteria()).pipe(
      retry({ count: MAX_RETRY_ATTEMPTS, delay: RETRY_DELAY_MS }),
      catchError(() => {
        this.loading.set(false);
        return EMPTY;
      }),
    );
  }
}
