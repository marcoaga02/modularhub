import { Component, computed, input, linkedSignal, output } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { TranslatePipe } from '@ngx-translate/core';
import { AutoFocus } from 'primeng/autofocus';
import { Button } from 'primeng/button';
import { InputText } from 'primeng/inputtext';
import { Message } from 'primeng/message';
import { Tooltip } from 'primeng/tooltip';
import { UUID } from 'app/core/api/models/uuid';
import {
  WorkflowStateRequest,
  WorkflowStateResponse,
  WorkflowTransition,
} from 'app/modules/taskdule/api/generated';
import { isDuplicateName } from 'app/modules/taskdule/pages/project-workflow/project-workflow.utils';
import {
  deleteBlockedReason,
  renamedTo,
  stateRequest,
} from 'app/modules/taskdule/pages/workflow-state-editor/workflow-state-editor.utils';
import { WorkflowStateSwitchesComponent } from 'app/modules/taskdule/pages/workflow-state-switches/workflow-state-switches.component';
import { WorkflowStateTagsComponent } from 'app/modules/taskdule/pages/workflow-state-tags/workflow-state-tags.component';
import { WorkflowStateTransitionsComponent } from 'app/modules/taskdule/pages/workflow-state-transitions/workflow-state-transitions.component';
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
    InputText,
    Message,
    Tooltip,
    WorkflowStateSwitchesComponent,
    WorkflowStateTagsComponent,
    WorkflowStateTransitionsComponent,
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

  private readonly stateName = computed(() => this.state().name);
  protected readonly editing = linkedSignal({ source: this.stateName, computation: () => false });
  protected readonly name = linkedSignal(() => this.stateName());
  protected readonly duplicateName = computed(() =>
    isDuplicateName(this.states(), this.name(), this.state().id),
  );
  protected readonly newName = computed(() =>
    this.duplicateName() ? undefined : renamedTo(this.stateName(), this.name()),
  );
  protected readonly deleteReason = computed(() =>
    deleteBlockedReason(this.state(), this.states()),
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

  protected emitUpdate(changes: Partial<WorkflowStateRequest>) {
    this.update.emit({ id: this.state().id, request: stateRequest(this.state(), changes) });
  }
}
