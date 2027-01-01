import { Component, computed, input, output, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { TranslatePipe } from '@ngx-translate/core';
import { Checkbox } from 'primeng/checkbox';
import { SelectButton } from 'primeng/selectbutton';
import { WorkflowStateResponse, WorkflowTransition } from 'app/modules/taskdule/api/generated';
import {
  toggleTransition,
  TRANSITION_DIRECTIONS,
  TransitionDirection,
  transitionOptions,
  TransitionOption,
} from 'app/modules/taskdule/pages/project-workflow/project-workflow.utils';
import { WorkflowStateTagsComponent } from 'app/modules/taskdule/pages/workflow-state-tags/workflow-state-tags.component';

@Component({
  selector: 'app-workflow-state-transitions',
  imports: [FormsModule, TranslatePipe, Checkbox, SelectButton, WorkflowStateTagsComponent],
  templateUrl: './workflow-state-transitions.component.html',
  host: { class: 'flex flex-col gap-4 px-6 py-4' },
})
export class WorkflowStateTransitionsComponent {
  readonly state = input.required<WorkflowStateResponse>();
  readonly states = input.required<WorkflowStateResponse[]>();
  readonly transitions = input.required<WorkflowTransition[]>();
  readonly transitionsChange = output<WorkflowTransition[]>();

  protected readonly directions = TRANSITION_DIRECTIONS;
  protected readonly direction = signal<TransitionDirection>('outgoing');

  protected readonly options = computed(() =>
    transitionOptions(this.states(), this.transitions(), this.state().id, this.direction()),
  );

  protected onOptionChange(option: TransitionOption) {
    this.transitionsChange.emit(toggleTransition(this.transitions(), option.transition));
  }
}
