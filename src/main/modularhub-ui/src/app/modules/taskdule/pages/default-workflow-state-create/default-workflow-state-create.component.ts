import { Component, computed, inject, input, output, signal } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';
import { Avatar } from 'primeng/avatar';
import { Button } from 'primeng/button';
import { ConfirmDialogService } from 'app/core/utils/services/confirm-dialog.service';
import {
  DefaultWorkflowStateRequest,
  DefaultWorkflowStateResponse,
} from 'app/modules/taskdule/api/generated';
import {
  sameStateNames,
  shownNameErrors,
  stateNamesErrors,
  toStateNames,
  toTranslations,
} from 'app/modules/taskdule/pages/default-workflow/default-workflow.utils';
import { DefaultWorkflowStateNamesComponent } from 'app/modules/taskdule/pages/default-workflow-state-names/default-workflow-state-names.component';
import { WorkflowStateCreateSwitchesComponent } from 'app/modules/taskdule/pages/workflow-state-create-switches/workflow-state-create-switches.component';

@Component({
  selector: 'app-default-workflow-state-create',
  imports: [
    TranslatePipe,
    Avatar,
    Button,
    DefaultWorkflowStateNamesComponent,
    WorkflowStateCreateSwitchesComponent,
  ],
  templateUrl: './default-workflow-state-create.component.html',
  host: {
    class: 'flex max-h-[40rem] flex-col lg:max-h-none overflow-hidden rounded-xl border bg-content',
  },
})
export class DefaultWorkflowStateCreateComponent {
  private readonly confirmDialog = inject(ConfirmDialogService);

  readonly states = input.required<DefaultWorkflowStateResponse[]>();
  readonly saving = input(false);
  readonly create = output<DefaultWorkflowStateRequest>();
  readonly cancelled = output<void>();

  protected readonly names = signal(toStateNames([]));
  protected readonly initialState = signal(false);
  protected readonly finalState = signal(false);
  private readonly submitted = signal(false);

  private readonly errors = computed(() => stateNamesErrors(this.states(), this.names()));
  protected readonly shownErrors = computed(() => shownNameErrors(this.errors(), this.submitted()));

  readonly hasChanges = computed(
    () =>
      !sameStateNames(this.names(), toStateNames([])) || this.initialState() || this.finalState(),
  );

  protected onCancelClick() {
    this.confirmDialog.confirmLeave(this.hasChanges(), () => this.cancelled.emit());
  }

  protected onCreateClick() {
    this.submitted.set(true);
    if (Object.keys(this.errors()).length > 0) {
      return;
    }

    this.create.emit({
      translations: toTranslations(this.names()),
      initialState: this.initialState(),
      finalState: this.finalState(),
    });
  }
}
