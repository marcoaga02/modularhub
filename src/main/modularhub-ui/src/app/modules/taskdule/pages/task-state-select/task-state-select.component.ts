import { NgTemplateOutlet } from '@angular/common';
import { booleanAttribute, Component, computed, input, output } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { TranslatePipe } from '@ngx-translate/core';
import { Select } from 'primeng/select';
import { Tag } from 'primeng/tag';
import { TaskStateResponse, WorkflowResponse } from 'app/modules/taskdule/api/generated';
import { selectableStates } from 'app/modules/taskdule/pages/task-detail/task-detail.utils';
import { INLINE_SELECT_CLASS } from 'app/modules/taskdule/utils/constants/task-select';

@Component({
  selector: 'app-task-state-select',
  imports: [NgTemplateOutlet, FormsModule, TranslatePipe, Select, Tag],
  templateUrl: './task-state-select.component.html',
  host: { class: 'block min-w-0' },
})
export class TaskStateSelectComponent {
  readonly state = input.required<TaskStateResponse>();
  readonly workflow = input.required<WorkflowResponse>();
  readonly readOnly = input(false);
  readonly bordered = input(false, { transform: booleanAttribute });
  readonly stateChange = output<TaskStateResponse>();

  protected readonly inlineClass = INLINE_SELECT_CLASS;
  protected readonly states = computed(() => selectableStates(this.workflow(), this.state()));
}
