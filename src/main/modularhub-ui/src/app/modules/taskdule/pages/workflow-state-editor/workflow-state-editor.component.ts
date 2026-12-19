import { Component, computed, input, linkedSignal, output, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { TranslatePipe } from '@ngx-translate/core';
import { AutoFocus } from 'primeng/autofocus';
import { Button } from 'primeng/button';
import { Checkbox } from 'primeng/checkbox';
import { InputText } from 'primeng/inputtext';
import { Message } from 'primeng/message';
import { SelectButton } from 'primeng/selectbutton';
import { ToggleSwitch } from 'primeng/toggleswitch';
import { Tooltip } from 'primeng/tooltip';
import { UUID } from 'app/core/api/models/uuid';
import {
  WorkflowStateRequest,
  WorkflowStateResponse,
  WorkflowTransition,
} from 'app/modules/taskdule/api/generated';
import {
  isDuplicateName,
  toggleTransition,
  TRANSITION_DIRECTIONS,
  TransitionDirection,
  transitionOptions,
  TransitionOption,
} from 'app/modules/taskdule/pages/project-workflow/project-workflow.utils';
import {
  deleteBlockedReason,
  finalSwitchRule,
  initialSwitchRule,
  renamedTo,
  stateRequest,
} from 'app/modules/taskdule/pages/workflow-state-editor/workflow-state-editor.utils';
import { WorkflowStateTagsComponent } from 'app/modules/taskdule/pages/workflow-state-tags/workflow-state-tags.component';
import { WorkflowStateWarningsComponent } from 'app/modules/taskdule/pages/workflow-state-warnings/workflow-state-warnings.component';

export interface WorkflowStateUpdate {
  id: UUID;
  request: WorkflowStateRequest;
}

@Component({
  selector: 'app-workflow-state-editor',
  imports: [
    FormsModule,
    TranslatePipe,
    AutoFocus,
    Button,
    Checkbox,
    InputText,
    Message,
    SelectButton,
    ToggleSwitch,
    Tooltip,
    WorkflowStateTagsComponent,
    WorkflowStateWarningsComponent,
  ],
  templateUrl: './workflow-state-editor.component.html',
  host: { class: 'flex max-h-[40rem] flex-col overflow-hidden rounded-xl border bg-content' },
})
export class WorkflowStateEditorComponent {
  readonly state = input.required<WorkflowStateResponse>();
  readonly states = input.required<WorkflowStateResponse[]>();
  readonly transitions = input.required<WorkflowTransition[]>();
  readonly update = output<WorkflowStateUpdate>();
  readonly remove = output<WorkflowStateResponse>();
  readonly transitionsChange = output<WorkflowTransition[]>();

  protected readonly directions = TRANSITION_DIRECTIONS;
  protected readonly direction = signal<TransitionDirection>('outgoing');

  private readonly stateName = computed(() => this.state().name);
  protected readonly editing = linkedSignal({ source: this.stateName, computation: () => false });
  protected readonly name = linkedSignal(() => this.stateName());
  protected readonly duplicateName = computed(() =>
    isDuplicateName(this.states(), this.name(), this.state().id),
  );
  protected readonly newName = computed(() =>
    this.duplicateName() ? undefined : renamedTo(this.stateName(), this.name()),
  );
  protected readonly initialRule = computed(() => initialSwitchRule(this.state()));
  protected readonly finalRule = computed(() => finalSwitchRule(this.state(), this.states()));
  protected readonly deleteReason = computed(() =>
    deleteBlockedReason(this.state(), this.states()),
  );
  protected readonly options = computed(() =>
    transitionOptions(this.states(), this.transitions(), this.state().id, this.direction()),
  );

  protected onRenameConfirm() {
    const name = this.newName();
    if (name) {
      this.emitUpdate({ name });
    }
  }

  protected onRenameCancel() {
    this.name.set(this.stateName());
    this.editing.set(false);
  }

  protected onDeleteClick() {
    this.remove.emit(this.state());
  }

  protected onInitialChange() {
    this.emitUpdate({ initialState: true });
  }

  protected onFinalChange(finalState: boolean) {
    this.emitUpdate({ finalState });
  }

  protected onOptionChange(option: TransitionOption) {
    this.transitionsChange.emit(toggleTransition(this.transitions(), option.transition));
  }

  private emitUpdate(changes: Partial<WorkflowStateRequest>) {
    this.update.emit({ id: this.state().id, request: stateRequest(this.state(), changes) });
  }
}
