import { booleanAttribute, Component, input, output } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { TranslatePipe } from '@ngx-translate/core';
import { Select } from 'primeng/select';
import { TaskPriority } from 'app/modules/taskdule/api/generated';
import { TaskPriorityComponent } from 'app/modules/taskdule/pages/task-priority/task-priority.component';
import { TASK_PRIORITIES } from 'app/modules/taskdule/utils/constants/task-priority';
import { INLINE_SELECT_CLASS } from 'app/modules/taskdule/utils/constants/task-select';

@Component({
  selector: 'app-task-priority-select',
  imports: [FormsModule, TranslatePipe, Select, TaskPriorityComponent],
  templateUrl: './task-priority-select.component.html',
  host: { class: 'block min-w-0' },
})
export class TaskPrioritySelectComponent {
  readonly priority = input.required<TaskPriority>();
  readonly readOnly = input(false);
  readonly bordered = input(false, { transform: booleanAttribute });
  readonly priorityChange = output<TaskPriority>();

  protected readonly inlineClass = INLINE_SELECT_CLASS;
  protected readonly priorities = TASK_PRIORITIES;
}
