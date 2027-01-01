import { Component, computed, input, linkedSignal, output, viewChild } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';
import { Button } from 'primeng/button';
import { Tooltip } from 'primeng/tooltip';
import { UUID } from 'app/core/api/models/uuid';
import { ClickToEditDirective } from 'app/core/utils/directives/click-to-edit.directive';
import {
  WorkflowStateRequest,
  WorkflowStateResponse,
  WorkflowTransition,
} from 'app/modules/taskdule/api/generated';
import { isDuplicateName } from 'app/modules/taskdule/pages/project-workflow/project-workflow.utils';
import {
  deleteBlockedReason,
  stateRequest,
} from 'app/modules/taskdule/pages/workflow-state-editor/workflow-state-editor.utils';
import { TextEditorComponent } from 'app/modules/taskdule/pages/text-editor/text-editor.component';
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
    TranslatePipe,
    Button,
    Tooltip,
    ClickToEditDirective,
    TextEditorComponent,
    WorkflowStateSwitchesComponent,
    WorkflowStateTagsComponent,
    WorkflowStateTransitionsComponent,
    WorkflowStateWarningsComponent,
  ],
  templateUrl: './workflow-state-editor.component.html',
  host: {
    class: 'flex max-h-[40rem] flex-col lg:max-h-none overflow-hidden rounded-xl border bg-content',
  },
})
export class WorkflowStateEditorComponent {
  readonly state = input.required<WorkflowStateResponse>();
  readonly states = input.required<WorkflowStateResponse[]>();
  readonly transitions = input.required<WorkflowTransition[]>();
  readonly update = output<WorkflowStateUpdate>();
  readonly remove = output<WorkflowStateResponse>();
  readonly transitionsChange = output<WorkflowTransition[]>();

  private readonly nameEditor = viewChild(TextEditorComponent);

  protected readonly nameMaxLength = 50;

  private readonly stateName = computed(() => this.state().name);
  protected readonly editing = linkedSignal({ source: this.stateName, computation: () => false });
  readonly hasChanges = computed(() => this.nameEditor()?.hasChanges() ?? false);
  protected readonly deleteReason = computed(() =>
    deleteBlockedReason(this.state(), this.states()),
  );

  protected readonly nameError = (name: string) =>
    isDuplicateName(this.states(), name, this.state().id)
      ? 'modules.taskdule.pages.project-workflow.state.duplicate-name'
      : undefined;

  protected onDeleteClick() {
    this.remove.emit(this.state());
  }

  protected emitUpdate(changes: Partial<WorkflowStateRequest>) {
    this.update.emit({ id: this.state().id, request: stateRequest(this.state(), changes) });
  }
}
