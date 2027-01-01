import { Component, input, output } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';
import {
  TaskDetailResponse,
  TaskPriority,
  TaskStateResponse,
  TaskUserResponse,
  WorkflowResponse,
} from 'app/modules/taskdule/api/generated';
import { TaskAssigneeSelectComponent } from 'app/modules/taskdule/pages/task-assignee-select/task-assignee-select.component';
import { TaskPrioritySelectComponent } from 'app/modules/taskdule/pages/task-priority-select/task-priority-select.component';
import { TaskStateSelectComponent } from 'app/modules/taskdule/pages/task-state-select/task-state-select.component';

@Component({
  selector: 'app-task-properties',
  imports: [
    TranslatePipe,
    TaskAssigneeSelectComponent,
    TaskPrioritySelectComponent,
    TaskStateSelectComponent,
  ],
  templateUrl: './task-properties.component.html',
  host: { class: 'flex flex-wrap gap-x-4 gap-y-3' },
})
export class TaskPropertiesComponent {
  readonly task = input.required<TaskDetailResponse>();
  readonly workflow = input.required<WorkflowResponse>();
  readonly members = input.required<TaskUserResponse[]>();
  readonly readOnly = input.required<boolean>();
  readonly stateChange = output<TaskStateResponse>();
  readonly priorityChange = output<TaskPriority>();
  readonly assigneeChange = output<TaskUserResponse | undefined>();
}
