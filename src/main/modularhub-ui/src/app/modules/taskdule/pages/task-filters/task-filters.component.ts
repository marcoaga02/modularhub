import { Component, computed, input, model } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { TranslatePipe } from '@ngx-translate/core';
import { Button } from 'primeng/button';
import { Checkbox } from 'primeng/checkbox';
import { IconField } from 'primeng/iconfield';
import { InputIcon } from 'primeng/inputicon';
import { InputText } from 'primeng/inputtext';
import { Popover } from 'primeng/popover';
import { WorkflowStateResponse } from 'app/modules/taskdule/api/generated';
import { NO_TASK_CRITERIA, TaskCriteria } from 'app/modules/taskdule/api/task-criteria';
import { TaskPriorityComponent } from 'app/modules/taskdule/pages/task-priority/task-priority.component';
import { TASK_PRIORITIES } from 'app/modules/taskdule/utils/constants/task-priority';

@Component({
  selector: 'app-task-filters',
  imports: [
    FormsModule,
    TranslatePipe,
    Button,
    Checkbox,
    IconField,
    InputIcon,
    InputText,
    Popover,
    TaskPriorityComponent,
  ],
  templateUrl: './task-filters.component.html',
  host: { class: 'flex flex-wrap items-center gap-2' },
})
export class TaskFiltersComponent {
  readonly states = input.required<WorkflowStateResponse[]>();
  readonly criteria = model.required<TaskCriteria>();

  protected readonly priorities = [...TASK_PRIORITIES].reverse();

  protected readonly selectedCount = computed(
    () => this.criteria().priorities.length + this.criteria().stateIds.length,
  );

  protected onChange(changes: Partial<TaskCriteria>) {
    this.criteria.update((criteria) => ({ ...criteria, ...changes }));
  }

  protected onClearAllClick() {
    this.criteria.set(NO_TASK_CRITERIA);
  }
}
