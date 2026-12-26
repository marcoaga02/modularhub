import { Component, computed, inject, signal } from '@angular/core';
import { ActivatedRoute } from '@angular/router';
import { TranslatePipe, TranslateService } from '@ngx-translate/core';
import { MessageService } from 'primeng/api';
import { Button } from 'primeng/button';
import { DialogService } from 'primeng/dynamicdialog';
import { Skeleton } from 'primeng/skeleton';
import { TableModule } from 'primeng/table';
import { Tag } from 'primeng/tag';
import { retry } from 'rxjs';
import { AccountService } from 'app/core/api/services/account.service';
import { EmptyStateComponent } from 'app/core/components/empty-state/empty-state.component';
import { FORM_DIALOG_CONFIG } from 'app/core/utils/constants/dialog';
import { MAX_RETRY_ATTEMPTS, RETRY_DELAY_MS } from 'app/core/utils/constants/retry';
import { ProjectResponse, TaskResponse } from 'app/modules/taskdule/api/generated';
import { TaskService } from 'app/modules/taskdule/api/services/task.service';
import {
  TaskFormComponent,
  TaskFormConfig,
} from 'app/modules/taskdule/pages/task-form/task-form.component';
import { TaskPriorityComponent } from 'app/modules/taskdule/pages/task-priority/task-priority.component';
import { TaskdulePermissions } from 'app/modules/taskdule/utils/constants/permissions';

const SKELETON_ROWS = 8;

@Component({
  selector: 'app-task-list',
  imports: [
    TranslatePipe,
    Button,
    Skeleton,
    TableModule,
    Tag,
    EmptyStateComponent,
    TaskPriorityComponent,
  ],
  templateUrl: './task-list.component.html',
  host: { class: 'flex flex-col gap-6' },
})
export class TaskListComponent {
  private readonly dialogService = inject(DialogService);
  private readonly translateService = inject(TranslateService);
  private readonly messageService = inject(MessageService);
  private readonly taskService = inject(TaskService);
  private readonly accountService = inject(AccountService);

  private readonly project: ProjectResponse = inject(ActivatedRoute).snapshot.data['project'];
  protected readonly skeletonRows = Array.from({ length: SKELETON_ROWS }, (_, index) => index);

  protected readonly loading = signal(true);
  protected readonly tasks = signal<TaskResponse[]>([]);

  protected readonly isEmpty = computed(() => !this.loading() && !this.tasks().length);
  protected readonly showSkeleton = computed(() => this.loading() && !this.tasks().length);
  protected readonly countKey = computed(
    () => `modules.taskdule.pages.task-list.count.${this.tasks().length === 1 ? 'one' : 'other'}`,
  );
  protected readonly canCreate = computed(() =>
    this.accountService.hasPermission(TaskdulePermissions.TASK_CREATE),
  );

  constructor() {
    this.loadTasks();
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
          this.loadTasks();
        }
      });
  }

  private loadTasks() {
    this.loading.set(true);

    this.taskService
      .getTasks(this.project.id)
      .pipe(retry({ count: MAX_RETRY_ATTEMPTS, delay: RETRY_DELAY_MS }))
      .subscribe({
        next: (tasks) => {
          this.tasks.set(tasks);
          this.loading.set(false);
        },
        error: () => this.loading.set(false),
      });
  }
}
