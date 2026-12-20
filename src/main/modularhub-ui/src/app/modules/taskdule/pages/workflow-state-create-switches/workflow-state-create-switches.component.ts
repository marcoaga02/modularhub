import { Component, model } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { TranslatePipe } from '@ngx-translate/core';
import { ToggleSwitch } from 'primeng/toggleswitch';

@Component({
  selector: 'app-workflow-state-create-switches',
  imports: [FormsModule, TranslatePipe, ToggleSwitch],
  templateUrl: './workflow-state-create-switches.component.html',
  host: { class: 'grid gap-4 sm:grid-cols-2' },
})
export class WorkflowStateCreateSwitchesComponent {
  readonly initialState = model(false);
  readonly finalState = model(false);

  protected onInitialChange(initialState: boolean) {
    this.initialState.set(initialState);
    if (initialState) {
      this.finalState.set(false);
    }
  }

  protected onFinalChange(finalState: boolean) {
    this.finalState.set(finalState);
    if (finalState) {
      this.initialState.set(false);
    }
  }
}
