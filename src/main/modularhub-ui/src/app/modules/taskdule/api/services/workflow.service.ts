import { inject, Injectable } from '@angular/core';
import { UUID } from 'app/core/api/models/uuid';
import {
  WorkflowApiService,
  WorkflowStateRequest,
  WorkflowTransition,
} from 'app/modules/taskdule/api/generated';

@Injectable({
  providedIn: 'root',
})
export class WorkflowService {
  private readonly workflowApi = inject(WorkflowApiService);

  getWorkflow(projectId: UUID) {
    return this.workflowApi.getWorkflow(projectId);
  }

  createState(projectId: UUID, state: WorkflowStateRequest) {
    return this.workflowApi.createWorkflowState(projectId, state);
  }

  updateState(projectId: UUID, stateId: UUID, state: WorkflowStateRequest) {
    return this.workflowApi.updateWorkflowState(projectId, stateId, state);
  }

  deleteState(projectId: UUID, stateId: UUID, targetStateId?: UUID) {
    return this.workflowApi.deleteWorkflowState(projectId, stateId, targetStateId);
  }

  reorderStates(projectId: UUID, stateIds: UUID[]) {
    return this.workflowApi.reorderWorkflowStates(projectId, { stateIds });
  }

  updateTransitions(projectId: UUID, transitions: WorkflowTransition[]) {
    return this.workflowApi.updateWorkflowTransitions(projectId, { transitions });
  }
}
