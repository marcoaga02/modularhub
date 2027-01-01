import { Component, inject, linkedSignal, signal, viewChild } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ActivatedRoute, Router } from '@angular/router';
import { TranslatePipe } from '@ngx-translate/core';
import { Button } from 'primeng/button';
import { Tooltip } from 'primeng/tooltip';
import { finalize, Observable, tap } from 'rxjs';
import { EmptyStateComponent } from 'app/core/components/empty-state/empty-state.component';
import { SectionTitleComponent } from 'app/core/components/section-title/section-title.component';
import { HasUnsavedChanges } from 'app/core/routing/unsaved-changes.guard';
import { ClickToEditDirective } from 'app/core/utils/directives/click-to-edit.directive';
import { ConfirmDialogService } from 'app/core/utils/services/confirm-dialog.service';
import { NotificationService } from 'app/core/utils/services/notification.service';
import {
  ProjectMemberResponse,
  ProjectPermission,
  ProjectResponse,
  TaskDetailResponse,
  TaskPriority,
  TaskStateResponse,
  TaskUserResponse,
  WorkflowResponse,
} from 'app/modules/taskdule/api/generated';
import { ProjectMemberService } from 'app/modules/taskdule/api/services/project-member.service';
import { TaskService } from 'app/modules/taskdule/api/services/task.service';
import { WorkflowService } from 'app/modules/taskdule/api/services/workflow.service';
import { TaskActivityComponent } from 'app/modules/taskdule/pages/task-activity/task-activity.component';
import { TaskPropertiesComponent } from 'app/modules/taskdule/pages/task-properties/task-properties.component';
import { TaskTextEditorComponent } from 'app/modules/taskdule/pages/task-text-editor/task-text-editor.component';
import { projectTasksUrl } from 'app/modules/taskdule/routing/urls';
import {
  TASK_DESCRIPTION_MAX_LENGTH,
  TASK_NAME_MAX_LENGTH,
} from 'app/modules/taskdule/utils/constants/task-limits';
import { injectWriteQueue } from 'app/modules/taskdule/utils/functions/write-queue.utils';

type TextField = 'name' | 'description';

@Component({
  selector: 'app-task-detail',
  imports: [
    TranslatePipe,
    Button,
    Tooltip,
    ClickToEditDirective,
    EmptyStateComponent,
    SectionTitleComponent,
    TaskActivityComponent,
    TaskPropertiesComponent,
    TaskTextEditorComponent,
  ],
  templateUrl: './task-detail.component.html',
  host: {
    class: 'flex h-full flex-col gap-4',
    '(window:beforeunload)': 'onBeforeUnload($event)',
  },
})
export class TaskDetailComponent implements HasUnsavedChanges {
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly confirmDialog = inject(ConfirmDialogService);
  private readonly notifications = inject(NotificationService);
  private readonly taskService = inject(TaskService);
  private readonly workflowService = inject(WorkflowService);
  private readonly projectMemberService = inject(ProjectMemberService);

  private readonly project: ProjectResponse = this.route.snapshot.data['project'];
  private readonly enqueue = injectWriteQueue(() => this.fetchTask());
  private readonly tasksUrl = projectTasksUrl(this.project.id);
  protected readonly canUpdate = this.project.permissions.includes(ProjectPermission.TaskUpdate);
  protected readonly canDelete = this.project.permissions.includes(ProjectPermission.TaskDelete);
  protected readonly nameMaxLength = TASK_NAME_MAX_LENGTH;
  protected readonly descriptionMaxLength = TASK_DESCRIPTION_MAX_LENGTH;

  private readonly editor = viewChild(TaskTextEditorComponent);

  private readonly savedTask = signal<TaskDetailResponse>(this.route.snapshot.data['task']);
  protected readonly workflow = signal<WorkflowResponse>({ states: [], transitions: [] });
  protected readonly members = signal<ProjectMemberResponse[]>([]);
  protected readonly editing = signal<TextField | null>(null);
  protected readonly saving = signal(false);

  protected readonly task = linkedSignal(() => this.savedTask());

  constructor() {
    this.workflowService
      .getWorkflow(this.project.id)
      .pipe(takeUntilDestroyed())
      .subscribe((workflow) => this.workflow.set(workflow));
    this.projectMemberService
      .getMembers(this.project.id)
      .pipe(takeUntilDestroyed())
      .subscribe((members) => this.members.set(members));
  }

  hasUnsavedChanges(): boolean {
    return this.editing() !== null && !!this.editor()?.hasChanges();
  }

  protected onEdit(field: TextField) {
    if (this.saving()) {
      return;
    }
    this.confirmDialog.confirmLeave(this.hasUnsavedChanges(), () => this.editing.set(field));
  }

  protected onDeleteClick() {
    this.confirmDialog.confirm(
      'modules.taskdule.pages.task-detail.delete.title',
      'modules.taskdule.pages.task-detail.delete.message',
      () => this.deleteTask(),
    );
  }

  protected onNameSave(name: string) {
    this.saveText(this.taskService.updateName(this.project.id, this.task().id, name));
  }

  protected onDescriptionSave(description: string) {
    this.saveText(
      this.taskService.updateDescription(this.project.id, this.task().id, description || undefined),
    );
  }

  protected onStateChange(state: TaskStateResponse) {
    this.saveProperty(
      { state },
      this.taskService.updateState(this.project.id, this.task().id, state.id),
    );
  }

  protected onPriorityChange(priority: TaskPriority) {
    this.saveProperty(
      { priority },
      this.taskService.updatePriority(this.project.id, this.task().id, priority),
    );
  }

  protected onAssigneeChange(assignee: TaskUserResponse | undefined) {
    this.saveProperty(
      { assignee },
      this.taskService.updateAssignee(this.project.id, this.task().id, assignee?.userId),
    );
  }

  protected onBeforeUnload(event: BeforeUnloadEvent) {
    if (this.hasUnsavedChanges()) {
      event.preventDefault();
    }
  }

  private saveText(update: Observable<TaskDetailResponse>) {
    this.saving.set(true);
    this.enqueue(
      update.pipe(
        tap((task) => {
          this.savedTask.set(task);
          this.editing.set(null);
        }),
        finalize(() => this.saving.set(false)),
      ),
    );
  }

  private saveProperty(
    change: Partial<TaskDetailResponse>,
    update: Observable<TaskDetailResponse>,
  ) {
    this.task.update((task) => ({ ...task, ...change }));
    this.enqueue(
      update.pipe(
        tap({
          next: (task) => this.savedTask.set(task),
          error: () => this.task.set(this.savedTask()),
        }),
      ),
    );
  }

  private fetchTask() {
    return this.taskService
      .getTask(this.project.id, this.task().id)
      .pipe(tap((task) => this.savedTask.set(task)));
  }

  private deleteTask() {
    this.taskService.deleteTask(this.project.id, this.task().id).subscribe(() => {
      this.editing.set(null);
      this.notifications.success('modules.taskdule.pages.task-detail.deletion-message');
      void this.router.navigate(this.tasksUrl, { queryParamsHandling: 'preserve' });
    });
  }
}
