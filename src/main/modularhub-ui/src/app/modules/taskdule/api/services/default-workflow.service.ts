import { inject, Injectable } from '@angular/core';
import { UUID } from 'app/core/api/models/uuid';
import {
  DefaultWorkflowApiService,
  DefaultWorkflowStateRequest,
  WorkflowTransition,
} from 'app/modules/taskdule/api/generated';

@Injectable({
  providedIn: 'root',
})
export class DefaultWorkflowService {
  private readonly defaultWorkflowApi = inject(DefaultWorkflowApiService);

  getWorkflow() {
    return this.defaultWorkflowApi.getDefaultWorkflow();
  }

  createState(state: DefaultWorkflowStateRequest) {
    return this.defaultWorkflowApi.createDefaultWorkflowState(state);
  }

  updateState(stateId: UUID, state: DefaultWorkflowStateRequest) {
    return this.defaultWorkflowApi.updateDefaultWorkflowState(stateId, state);
  }

  deleteState(stateId: UUID) {
    return this.defaultWorkflowApi.deleteDefaultWorkflowState(stateId);
  }

  reorderStates(stateIds: UUID[]) {
    return this.defaultWorkflowApi.reorderDefaultWorkflowStates({ stateIds });
  }

  updateTransitions(transitions: WorkflowTransition[]) {
    return this.defaultWorkflowApi.updateDefaultWorkflowTransitions({ transitions });
  }
}
