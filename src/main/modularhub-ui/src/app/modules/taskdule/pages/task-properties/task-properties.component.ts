import { Component, computed, input, output } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';
import { DetailRowComponent } from 'app/core/components/detail-row/detail-row.component';
import { LocalizedDatePipe } from 'app/core/utils/pipes/localized-date-pipe';
import {
  TaskDetailResponse,
  TaskPriority,
  TaskStateResponse,
  TaskUserResponse,
  WorkflowResponse,
} from 'app/modules/taskdule/api/generated';
import { TaskAssigneeSelectComponent } from 'app/modules/taskdule/pages/task-assignee-select/task-assignee-select.component';
import { TaskAssigneeComponent } from 'app/modules/taskdule/pages/task-assignee/task-assignee.component';
import { taskAudit } from 'app/modules/taskdule/pages/task-detail/task-detail.utils';
import { TaskPrioritySelectComponent } from 'app/modules/taskdule/pages/task-priority-select/task-priority-select.component';
import { TaskStateSelectComponent } from 'app/modules/taskdule/pages/task-state-select/task-state-select.component';

@Component({
  selector: 'app-task-properties',
  imports: [
    TranslatePipe,
    LocalizedDatePipe,
    DetailRowComponent,
    TaskAssigneeComponent,
    TaskAssigneeSelectComponent,
    TaskPrioritySelectComponent,
    TaskStateSelectComponent,
  ],
  templateUrl: './task-properties.component.html',
})
export class TaskPropertiesComponent {
  readonly task = input.required<TaskDetailResponse>();
  readonly workflow = input.required<WorkflowResponse>();
  readonly members = input.required<TaskUserResponse[]>();
  readonly readOnly = input.required<boolean>();
  readonly stateChange = output<TaskStateResponse>();
  readonly priorityChange = output<TaskPriority>();
  readonly assigneeChange = output<TaskUserResponse | undefined>();

  protected readonly audit = computed(() => taskAudit(this.task()));
}
