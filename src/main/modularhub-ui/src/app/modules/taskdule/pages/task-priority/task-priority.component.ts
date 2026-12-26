import { Component, computed, input } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';
import { TaskPriority } from 'app/modules/taskdule/api/generated';
import { TASK_PRIORITY_ICONS } from 'app/modules/taskdule/utils/constants/task-priority';

@Component({
  selector: 'app-task-priority',
  imports: [TranslatePipe],
  templateUrl: './task-priority.component.html',
  host: { class: 'flex items-center gap-2' },
})
export class TaskPriorityComponent {
  readonly priority = input.required<TaskPriority>();

  protected readonly icon = computed(() => TASK_PRIORITY_ICONS[this.priority()]);
}
