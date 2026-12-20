import { Component, computed, input, output } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { TranslatePipe } from '@ngx-translate/core';
import { ToggleSwitch } from 'primeng/toggleswitch';
import { WorkflowStateResponse } from 'app/modules/taskdule/api/generated';
import {
  finalSwitchRule,
  initialSwitchRule,
} from 'app/modules/taskdule/pages/workflow-state-editor/workflow-state-editor.utils';

export type WorkflowStateFlags = Partial<
  Pick<WorkflowStateResponse, 'initialState' | 'finalState'>
>;

@Component({
  selector: 'app-workflow-state-switches',
  imports: [FormsModule, TranslatePipe, ToggleSwitch],
  templateUrl: './workflow-state-switches.component.html',
  host: { class: 'grid gap-4 sm:grid-cols-2' },
})
export class WorkflowStateSwitchesComponent {
  readonly state = input.required<WorkflowStateResponse>();
  readonly states = input.required<WorkflowStateResponse[]>();
  readonly flagsChange = output<WorkflowStateFlags>();

  protected readonly initialRule = computed(() => initialSwitchRule(this.state()));
  protected readonly finalRule = computed(() => finalSwitchRule(this.state(), this.states()));

  protected onInitialChange() {
    this.flagsChange.emit({ initialState: true });
  }

  protected onFinalChange(finalState: boolean) {
    this.flagsChange.emit({ finalState });
  }
}
