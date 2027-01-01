import {
  CdkDrag,
  CdkDragDrop,
  CdkDragHandle,
  CdkDragPreview,
  CdkDropList,
  moveItemInArray,
} from '@angular/cdk/drag-drop';
import { CdkScrollable } from '@angular/cdk/scrolling';
import { Component, computed, DestroyRef, inject, signal } from '@angular/core';
import { takeUntilDestroyed, toSignal } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { TranslatePipe } from '@ngx-translate/core';
import { Button } from 'primeng/button';
import { DialogService } from 'primeng/dynamicdialog';
import { SelectButton } from 'primeng/selectbutton';
import { Skeleton } from 'primeng/skeleton';
import { TableModule } from 'primeng/table';
import { Tooltip } from 'primeng/tooltip';
import {
  catchError,
  debounceTime,
  defer,
  EMPTY,
  map,
  merge,
  Observable,
  Subject,
  switchMap,
} from 'rxjs';
import { UUID } from 'app/core/api/models/uuid';
import { DragHandleComponent } from 'app/core/components/drag-handle/drag-handle.component';
import { EmptyStateComponent } from 'app/core/components/empty-state/empty-state.component';
import { AccountService } from 'app/core/api/services/account.service';
import { ItemCountComponent } from 'app/core/components/item-count/item-count.component';
import { LoadErrorComponent } from 'app/core/components/load-error/load-error.component';
import { FORM_DIALOG_CONFIG } from 'app/core/utils/constants/dialog';
import { NotificationService } from 'app/core/utils/services/notification.service';
import { range } from 'app/core/utils/functions/collection.utils';
import {
  ProjectMemberResponse,
  ProjectPermission,
  ProjectResponse,
  TaskPriority,
  TaskResponse,
  TaskStateResponse,
  TaskUserResponse,
  WorkflowResponse,
} from 'app/modules/taskdule/api/generated';
import { ProjectMemberService } from 'app/modules/taskdule/api/services/project-member.service';
import { TaskService } from 'app/modules/taskdule/api/services/task.service';
import { WorkflowService } from 'app/modules/taskdule/api/services/workflow.service';
import { NO_TASK_CRITERIA, TaskCriteria } from 'app/modules/taskdule/api/task-criteria';
import { TaskAssigneeSelectComponent } from 'app/modules/taskdule/pages/task-assignee-select/task-assignee-select.component';
import { TaskBoardComponent } from 'app/modules/taskdule/pages/task-board/task-board.component';
import { TaskFiltersComponent } from 'app/modules/taskdule/pages/task-filters/task-filters.component';
import {
  TaskFormComponent,
  TaskFormConfig,
} from 'app/modules/taskdule/pages/task-form/task-form.component';
import { TaskPrioritySelectComponent } from 'app/modules/taskdule/pages/task-priority-select/task-priority-select.component';
import { TaskStateSelectComponent } from 'app/modules/taskdule/pages/task-state-select/task-state-select.component';
import { currentUserFirst } from 'app/modules/taskdule/utils/functions/people.utils';
import { injectWriteQueue } from 'app/modules/taskdule/utils/functions/write-queue.utils';

type TaskView = 'list' | 'board';

const TASK_VIEWS: { value: TaskView; icon: string }[] = [
  { value: 'list', icon: 'pi pi-list' },
  { value: 'board', icon: 'pi pi-objects-column' },
];
const SKELETON_ROWS = 8;
const FILTER_DEBOUNCE_MS = 200;

@Component({
  selector: 'app-task-list',
  imports: [
    CdkDrag,
    CdkDragHandle,
    CdkDragPreview,
    CdkDropList,
    CdkScrollable,
    FormsModule,
    RouterLink,
    TranslatePipe,
    Button,
    SelectButton,
    Skeleton,
    TableModule,
    Tooltip,
    DragHandleComponent,
    EmptyStateComponent,
    ItemCountComponent,
    LoadErrorComponent,
    TaskAssigneeSelectComponent,
    TaskBoardComponent,
    TaskFiltersComponent,
    TaskPrioritySelectComponent,
    TaskStateSelectComponent,
  ],
  templateUrl: './task-list.component.html',
  host: { class: 'flex h-full flex-col gap-6' },
})
export class TaskListComponent {
  private readonly destroyRef = inject(DestroyRef);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly dialogService = inject(DialogService);
  private readonly notifications = inject(NotificationService);
  private readonly accountService = inject(AccountService);
  private readonly taskService = inject(TaskService);
  private readonly workflowService = inject(WorkflowService);
  private readonly projectMemberService = inject(ProjectMemberService);

  private readonly project: ProjectResponse = this.route.snapshot.data['project'];
  private readonly enqueue = injectWriteQueue(() =>
    defer(() => {
      this.reloadSubject.next();
      return EMPTY;
    }),
  );
  protected readonly canCreate = this.project.permissions.includes(ProjectPermission.TaskCreate);
  protected readonly canUpdate = this.project.permissions.includes(ProjectPermission.TaskUpdate);
  protected readonly views = TASK_VIEWS;
  protected readonly skeletonRows = range(SKELETON_ROWS);
  protected readonly noCriteria = NO_TASK_CRITERIA;
  protected readonly trackById = (_: number, { id }: TaskResponse) => id;

  protected readonly view = toSignal(
    this.route.queryParamMap.pipe(
      map((params): TaskView => (params.get('view') === 'board' ? 'board' : 'list')),
    ),
    { requireSync: true },
  );
  protected readonly loading = signal(true);
  protected readonly loadFailed = signal(false);
  protected readonly tasks = signal<TaskResponse[]>([]);
  protected readonly total = signal<number | undefined>(undefined);
  protected readonly workflow = signal<WorkflowResponse>({ states: [], transitions: [] });
  protected readonly members = signal<ProjectMemberResponse[]>([]);
  protected readonly criteria = signal(NO_TASK_CRITERIA);
  private readonly filterSubject = new Subject<void>();
  private readonly reloadSubject = new Subject<void>();

  protected readonly showSkeleton = computed(() => this.loading() && this.total() === undefined);
  protected readonly isProjectEmpty = computed(
    () => !this.showSkeleton() && !this.loadFailed() && !this.total(),
  );
  protected readonly isFilteredEmpty = computed(() => !this.showSkeleton() && !this.tasks().length);
  protected readonly people = computed(() =>
    currentUserFirst(this.members(), this.accountService.account()),
  );
  protected readonly countKey = computed(() => {
    const count = this.tasks().length < (this.total() ?? 0) ? 'filtered-count' : 'count';
    return `modules.taskdule.pages.task-list.${count}`;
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

    this.loadData();
  }

  protected loadData() {
    this.reloadSubject.next();
    this.loadWorkflow();
    this.loadMembers();
  }

  protected onViewChange(view: TaskView) {
    void this.router.navigate([], {
      relativeTo: this.route,
      queryParams: { view: view === 'board' ? view : null },
    });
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
          this.notifications.success('modules.taskdule.pages.task-list.creation-message');
          this.reloadSubject.next();
        }
      });
  }

  protected onCriteriaChange(criteria: TaskCriteria) {
    this.criteria.set(criteria);
    this.filterSubject.next();
  }

  protected onDrop({ previousIndex, currentIndex }: CdkDragDrop<unknown>) {
    if (previousIndex === currentIndex) {
      return;
    }

    const tasks = [...this.tasks()];
    moveItemInArray(tasks, previousIndex, currentIndex);
    this.tasks.set(tasks);
    this.enqueue(
      this.taskService.updatePosition(
        this.project.id,
        tasks[currentIndex].id,
        tasks[currentIndex - 1]?.id,
      ),
    );
  }

  protected onPriorityChange(taskId: UUID, priority: TaskPriority) {
    this.saveProperty(
      taskId,
      { priority },
      this.taskService.updatePriority(this.project.id, taskId, priority),
    );
  }

  protected onAssigneeChange(taskId: UUID, assignee: TaskUserResponse | undefined) {
    this.saveProperty(
      taskId,
      { assignee },
      this.taskService.updateAssignee(this.project.id, taskId, assignee?.userId),
    );
  }

  protected onStateChange(taskId: UUID, state: TaskStateResponse) {
    this.saveProperty(
      taskId,
      { state },
      this.taskService.updateState(this.project.id, taskId, state.id),
    );
  }

  private saveProperty(taskId: UUID, change: Partial<TaskResponse>, update: Observable<unknown>) {
    this.tasks.update((tasks) =>
      tasks.map((task) => (task.id === taskId ? { ...task, ...change } : task)),
    );
    this.enqueue(update);
  }

  private loadWorkflow() {
    this.workflowService
      .getWorkflow(this.project.id)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe((workflow) => this.workflow.set(workflow));
  }

  private loadMembers() {
    this.projectMemberService
      .getMembers(this.project.id)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe((members) => this.members.set(members));
  }

  private loadTasks() {
    this.loading.set(true);
    this.loadFailed.set(false);

    return this.taskService.getTasks(this.project.id, this.criteria()).pipe(
      catchError(() => {
        this.loading.set(false);
        this.loadFailed.set(!this.tasks().length);
        return EMPTY;
      }),
    );
  }
}
