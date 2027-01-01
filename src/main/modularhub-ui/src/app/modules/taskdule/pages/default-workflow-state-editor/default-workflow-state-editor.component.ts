import { Component, computed, input, linkedSignal, output } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';
import { Button } from 'primeng/button';
import { Tooltip } from 'primeng/tooltip';
import { UUID } from 'app/core/api/models/uuid';
import { injectCurrentLang } from 'app/core/utils/functions/language.utils';
import {
  DefaultWorkflowStateRequest,
  DefaultWorkflowStateResponse,
  WorkflowTransition,
} from 'app/modules/taskdule/api/generated';
import {
  defaultStateRequest,
  sameStateNames,
  stateNamesErrors,
  toLocalizedState,
  toLocalizedStates,
  toStateNames,
  toTranslations,
} from 'app/modules/taskdule/pages/default-workflow/default-workflow.utils';
import { DefaultWorkflowStateNamesComponent } from 'app/modules/taskdule/pages/default-workflow-state-names/default-workflow-state-names.component';
import { deleteBlockedReason } from 'app/modules/taskdule/pages/workflow-state-editor/workflow-state-editor.utils';
import { WorkflowStateSwitchesComponent } from 'app/modules/taskdule/pages/workflow-state-switches/workflow-state-switches.component';
import { WorkflowStateTagsComponent } from 'app/modules/taskdule/pages/workflow-state-tags/workflow-state-tags.component';
import { WorkflowStateTransitionsComponent } from 'app/modules/taskdule/pages/workflow-state-transitions/workflow-state-transitions.component';
import { WorkflowStateWarningsComponent } from 'app/modules/taskdule/pages/workflow-state-warnings/workflow-state-warnings.component';

export interface DefaultWorkflowStateUpdate {
  id: UUID;
  request: DefaultWorkflowStateRequest;
}

@Component({
  selector: 'app-default-workflow-state-editor',
  imports: [
    TranslatePipe,
    Button,
    Tooltip,
    DefaultWorkflowStateNamesComponent,
    WorkflowStateSwitchesComponent,
    WorkflowStateTagsComponent,
    WorkflowStateTransitionsComponent,
    WorkflowStateWarningsComponent,
  ],
  templateUrl: './default-workflow-state-editor.component.html',
  host: {
    class: 'flex max-h-[40rem] flex-col lg:max-h-none overflow-hidden rounded-xl border bg-content',
  },
})
export class DefaultWorkflowStateEditorComponent {
  private readonly currentLang = injectCurrentLang();

  readonly state = input.required<DefaultWorkflowStateResponse>();
  readonly states = input.required<DefaultWorkflowStateResponse[]>();
  readonly transitions = input.required<WorkflowTransition[]>();
  readonly update = output<DefaultWorkflowStateUpdate>();
  readonly remove = output<DefaultWorkflowStateResponse>();
  readonly transitionsChange = output<WorkflowTransition[]>();

  private readonly savedNames = computed(
    () => ({ id: this.state().id, names: toStateNames(this.state().translations) }),
    { equal: (a, b) => a.id === b.id && sameStateNames(a.names, b.names) },
  );
  protected readonly editing = linkedSignal({ source: this.savedNames, computation: () => false });
  protected readonly names = linkedSignal(() => this.savedNames().names);

  protected readonly localizedState = computed(() =>
    toLocalizedState(this.state(), this.currentLang()),
  );
  protected readonly localizedStates = computed(() =>
    toLocalizedStates(this.states(), this.currentLang()),
  );
  protected readonly errors = computed(() =>
    stateNamesErrors(this.states(), this.names(), this.state().id),
  );
  readonly hasChanges = computed(
    () => this.editing() && !sameStateNames(this.savedNames().names, this.names()),
  );
  protected readonly canSaveNames = computed(
    () => this.hasChanges() && Object.keys(this.errors()).length === 0,
  );
  protected readonly deleteReason = computed(() =>
    deleteBlockedReason(this.localizedState(), this.localizedStates()),
  );

  protected onDeleteClick() {
    this.remove.emit(this.state());
  }

  protected onNamesCancel() {
    this.names.set(this.savedNames().names);
    this.editing.set(false);
  }

  protected onNamesSave() {
    if (this.canSaveNames()) {
      this.emitUpdate({ translations: toTranslations(this.names()) });
    }
  }

  protected emitUpdate(changes: Partial<DefaultWorkflowStateRequest>) {
    this.update.emit({ id: this.state().id, request: defaultStateRequest(this.state(), changes) });
  }
}
