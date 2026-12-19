import { WorkflowStateRequest, WorkflowStateResponse } from 'app/modules/taskdule/api/generated';

export interface SwitchRule {
  disabled: boolean;
  hint: string;
}

export function renamedTo(name: string, typed: string): string | undefined {
  const newName = typed.trim();
  return newName && newName !== name ? newName : undefined;
}

export function stateRequest(
  state: WorkflowStateResponse,
  changes: Partial<WorkflowStateRequest>,
): WorkflowStateRequest {
  return {
    name: state.name,
    initialState: state.initialState,
    finalState: state.finalState,
    ...changes,
  };
}

export function initialSwitchRule(state: WorkflowStateResponse): SwitchRule {
  if (state.initialState) {
    return { disabled: true, hint: 'initial-locked' };
  }
  if (state.finalState) {
    return { disabled: true, hint: 'final-not-initial' };
  }
  return { disabled: false, hint: 'initial' };
}

export function finalSwitchRule(
  state: WorkflowStateResponse,
  states: WorkflowStateResponse[],
): SwitchRule {
  if (state.initialState) {
    return { disabled: true, hint: 'initial-not-final' };
  }
  if (isOnlyFinal(state, states)) {
    return { disabled: true, hint: 'last-final' };
  }
  return { disabled: false, hint: 'final' };
}

export function deleteBlockedReason(
  state: WorkflowStateResponse,
  states: WorkflowStateResponse[],
): string | undefined {
  if (state.initialState) {
    return 'initial';
  }
  return isOnlyFinal(state, states) ? 'last-final' : undefined;
}

function isOnlyFinal(state: WorkflowStateResponse, states: WorkflowStateResponse[]): boolean {
  return state.finalState && states.filter((s) => s.finalState).length === 1;
}
