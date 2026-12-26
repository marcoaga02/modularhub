import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { TranslatePipe } from '@ngx-translate/core';
import { Button } from 'primeng/button';
import { DynamicDialogConfig, DynamicDialogRef } from 'primeng/dynamicdialog';
import { InputText } from 'primeng/inputtext';
import { Message } from 'primeng/message';
import { Select } from 'primeng/select';
import { Textarea } from 'primeng/textarea';
import { ProjectResponse, TaskPriority } from 'app/modules/taskdule/api/generated';
import { TaskService } from 'app/modules/taskdule/api/services/task.service';
import { TaskPriorityComponent } from 'app/modules/taskdule/pages/task-priority/task-priority.component';
import { toTaskCreateRequest } from 'app/modules/taskdule/pages/task-form/task-form.utils';
import { TASK_PRIORITIES } from 'app/modules/taskdule/utils/constants/task-priority';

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
    TaskPriorityComponent,
  ],
  templateUrl: './task-form.component.html',
  host: { class: 'flex min-h-0 flex-1 flex-col' },
})
export class TaskFormComponent {
  private readonly formBuilder = inject(FormBuilder);
  private readonly config = inject<DynamicDialogConfig<TaskFormConfig>>(DynamicDialogConfig);
  private readonly ref = inject(DynamicDialogRef);
  private readonly taskService = inject(TaskService);

  protected readonly project = this.config.data!.project;
  protected readonly priorities = TASK_PRIORITIES;
  protected readonly nameMaxLength = 255;
  protected readonly descriptionMaxLength = 5000;

  protected readonly saving = signal(false);
  protected readonly taskForm = this.formBuilder.nonNullable.group({
    name: ['', [Validators.required, Validators.pattern(/\S/)]],
    description: [''],
    priority: [TaskPriority.Medium],
  });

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
