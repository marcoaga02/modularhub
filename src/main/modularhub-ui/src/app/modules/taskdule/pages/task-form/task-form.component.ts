import { Component, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule } from '@angular/forms';
import { TranslatePipe, TranslateService } from '@ngx-translate/core';
import { Button } from 'primeng/button';
import { DynamicDialogConfig, DynamicDialogRef } from 'primeng/dynamicdialog';
import { InputText } from 'primeng/inputtext';
import { Message } from 'primeng/message';
import { Select } from 'primeng/select';
import { Textarea } from 'primeng/textarea';
import { retry } from 'rxjs';
import { UUID } from 'app/core/api/models/uuid';
import { AccountService } from 'app/core/api/services/account.service';
import { MAX_RETRY_ATTEMPTS, RETRY_DELAY_MS } from 'app/core/utils/constants/retry';
import { requiredText } from 'app/core/utils/functions/form.utils';
import {
  ProjectMemberResponse,
  ProjectResponse,
  TaskPriority,
} from 'app/modules/taskdule/api/generated';
import { ProjectMemberService } from 'app/modules/taskdule/api/services/project-member.service';
import { TaskService } from 'app/modules/taskdule/api/services/task.service';
import { TaskAssigneeComponent } from 'app/modules/taskdule/pages/task-assignee/task-assignee.component';
import { TaskPriorityComponent } from 'app/modules/taskdule/pages/task-priority/task-priority.component';
import {
  toAssigneeOptions,
  toTaskCreateRequest,
} from 'app/modules/taskdule/pages/task-form/task-form.utils';
import {
  TASK_DESCRIPTION_MAX_LENGTH,
  TASK_NAME_MAX_LENGTH,
} from 'app/modules/taskdule/utils/constants/task-limits';
import { TASK_PRIORITIES } from 'app/modules/taskdule/utils/constants/task-priority';
import { currentUserFirst } from 'app/modules/taskdule/utils/functions/people.utils';

export interface TaskFormConfig {
  project: ProjectResponse;
}

@Component({
  selector: 'app-task-form',
  imports: [
    ReactiveFormsModule,
    TranslatePipe,
    Button,
    InputText,
    Message,
    Select,
    Textarea,
    TaskAssigneeComponent,
    TaskPriorityComponent,
  ],
  templateUrl: './task-form.component.html',
  host: { class: 'flex min-h-0 flex-1 flex-col' },
})
export class TaskFormComponent {
  private readonly formBuilder = inject(FormBuilder);
  private readonly config = inject<DynamicDialogConfig<TaskFormConfig>>(DynamicDialogConfig);
  private readonly ref = inject(DynamicDialogRef);
  private readonly translateService = inject(TranslateService);
  private readonly accountService = inject(AccountService);
  private readonly taskService = inject(TaskService);
  private readonly projectMemberService = inject(ProjectMemberService);

  protected readonly project = this.config.data!.project;
  protected readonly priorities = TASK_PRIORITIES;
  protected readonly nameMaxLength = TASK_NAME_MAX_LENGTH;
  protected readonly descriptionMaxLength = TASK_DESCRIPTION_MAX_LENGTH;

  protected readonly saving = signal(false);
  private readonly members = signal<ProjectMemberResponse[]>([]);
  protected readonly taskForm = this.formBuilder.nonNullable.group({
    name: ['', requiredText],
    description: [''],
    priority: [TaskPriority.Medium],
    assigneeId: [null as UUID | null],
  });

  protected readonly assigneeOptions = computed(() =>
    toAssigneeOptions(
      currentUserFirst(this.members(), this.accountService.account()),
      this.translateService.instant('modules.taskdule.pages.task-assignee.unassigned'),
    ),
  );

  constructor() {
    this.projectMemberService
      .getMembers(this.project.id)
      .pipe(retry({ count: MAX_RETRY_ATTEMPTS, delay: RETRY_DELAY_MS }), takeUntilDestroyed())
      .subscribe((members) => this.members.set(members));
  }

  protected onCancelClick() {
    this.ref.close();
  }

  protected onCreateClick() {
    if (this.taskForm.invalid) {
      this.taskForm.markAllAsTouched();
      return;
    }

    this.saving.set(true);
    this.taskService
      .createTask(this.project.id, toTaskCreateRequest(this.taskForm.getRawValue()))
      .subscribe({
        next: (task) => this.ref.close(task),
        error: () => this.saving.set(false),
      });
  }
}
