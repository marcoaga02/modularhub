import { UUID } from 'app/core/api/models/uuid';
import { WorkflowStateResponse, WorkflowTransition } from 'app/modules/taskdule/api/generated';

export function targetStates(
  states: WorkflowStateResponse[],
  stateId: UUID,
): WorkflowStateResponse[] {
  return states.filter((state) => state.id !== stateId);
}

export function transitionCount(transitions: WorkflowTransition[], stateId: UUID): number {
  return transitions.filter((t) => t.from === stateId || t.to === stateId).length;
}
