import { Component, computed, inject, input, output, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { TranslatePipe } from '@ngx-translate/core';
import { AutoFocus } from 'primeng/autofocus';
import { Button } from 'primeng/button';
import { InputText } from 'primeng/inputtext';
import { Message } from 'primeng/message';
import { ToggleSwitch } from 'primeng/toggleswitch';
import { ConfirmDialogService } from 'app/core/utils/services/confirm-dialog.service';
import { WorkflowStateRequest, WorkflowStateResponse } from 'app/modules/taskdule/api/generated';
import { stateNameError } from 'app/modules/taskdule/pages/workflow-state-create/workflow-state-create.utils';

@Component({
  selector: 'app-workflow-state-create',
  imports: [FormsModule, TranslatePipe, AutoFocus, Button, InputText, Message, ToggleSwitch],
  templateUrl: './workflow-state-create.component.html',
  host: { class: 'flex max-h-[40rem] flex-col overflow-hidden rounded-xl border bg-content' },
})
export class WorkflowStateCreateComponent {
  private readonly confirmDialog = inject(ConfirmDialogService);

  readonly states = input.required<WorkflowStateResponse[]>();
  readonly saving = input(false);
  readonly create = output<WorkflowStateRequest>();
  readonly cancelled = output<void>();

  readonly name = signal('');
  protected readonly initialState = signal(false);
  protected readonly finalState = signal(false);
  private readonly submitted = signal(false);

  private readonly nameError = computed(() => stateNameError(this.states(), this.name()));
  protected readonly shownNameError = computed(() => {
    const error = this.nameError();
    return error === 'duplicate-name' || this.submitted() ? error : undefined;
  });

  readonly hasChanges = computed(() => !!this.name() || this.initialState() || this.finalState());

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

  protected onCancelClick() {
    if (this.hasChanges()) {
      this.confirmDialog.confirmDiscardChanges(() => this.cancelled.emit());
    } else {
      this.cancelled.emit();
    }
  }

  protected onCreateClick() {
    this.submitted.set(true);
    if (this.nameError()) {
      return;
    }

    this.create.emit({
      name: this.name().trim(),
      initialState: this.initialState(),
      finalState: this.finalState(),
    });
  }
}
