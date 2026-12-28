import { Component, computed, input, model, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { TranslatePipe } from '@ngx-translate/core';
import { Button } from 'primeng/button';
import { Checkbox } from 'primeng/checkbox';
import { IconField } from 'primeng/iconfield';
import { InputIcon } from 'primeng/inputicon';
import { InputText } from 'primeng/inputtext';
import { Popover } from 'primeng/popover';
import { ProjectMemberResponse, WorkflowStateResponse } from 'app/modules/taskdule/api/generated';
import { NO_TASK_CRITERIA, TaskCriteria } from 'app/modules/taskdule/api/task-criteria';
import { TaskAssigneeComponent } from 'app/modules/taskdule/pages/task-assignee/task-assignee.component';
import { TaskPriorityComponent } from 'app/modules/taskdule/pages/task-priority/task-priority.component';
import { TASK_PRIORITIES } from 'app/modules/taskdule/utils/constants/task-priority';
import { filterPeople } from 'app/modules/taskdule/utils/functions/people.utils';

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
    TaskAssigneeComponent,
    TaskPriorityComponent,
  ],
  templateUrl: './task-filters.component.html',
  host: { class: 'flex flex-wrap items-center gap-2' },
})
export class TaskFiltersComponent {
  readonly states = input.required<WorkflowStateResponse[]>();
  readonly people = input.required<ProjectMemberResponse[]>();
  readonly criteria = model.required<TaskCriteria>();

  protected readonly priorities = [...TASK_PRIORITIES].reverse();

  protected readonly peopleSearch = signal('');

  protected readonly shownPeople = computed(() => filterPeople(this.people(), this.peopleSearch()));
  protected readonly selectedCount = computed(() => {
    const { priorities, stateIds, assigneeIds, unassigned } = this.criteria();
    return priorities.length + stateIds.length + assigneeIds.length + Number(unassigned);
  });

  protected onChange(changes: Partial<TaskCriteria>) {
    this.criteria.update((criteria) => ({ ...criteria, ...changes }));
  }

  protected onClearAllClick() {
    this.criteria.set(NO_TASK_CRITERIA);
  }
}
