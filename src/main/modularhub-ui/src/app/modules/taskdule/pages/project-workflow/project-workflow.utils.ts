import { UUID } from 'app/core/api/models/uuid';
import { WorkflowStateResponse, WorkflowTransition } from 'app/modules/taskdule/api/generated';

export type TransitionDirection = 'outgoing' | 'incoming';

export const TRANSITION_DIRECTIONS: TransitionDirection[] = ['outgoing', 'incoming'];

export const TRANSITION_ICONS: Record<TransitionDirection, string> = {
  outgoing: 'pi pi-arrow-right',
  incoming: 'pi pi-arrow-left',
};

export interface TransitionOption {
  state: WorkflowStateResponse;
  transition: WorkflowTransition;
  checked: boolean;
}

export interface StateTransitions {
  state: WorkflowStateResponse;
  unreachable: boolean;
  deadEnd: boolean;
}

export function stateTransitions(
  state: WorkflowStateResponse,
  transitions: WorkflowTransition[],
): StateTransitions {
  return {
    state,
    unreachable: !state.initialState && !transitions.some((t) => t.to === state.id),
    deadEnd: !state.finalState && !transitions.some((t) => t.from === state.id),
  };
}

export function shownState<S extends Pick<WorkflowStateResponse, 'id' | 'initialState'>>(
  states: S[],
  selectedId: UUID | null,
): S | undefined {
  return (
    states.find((state) => state.id === selectedId) ?? states.find((state) => state.initialState)
  );
}

export function isDuplicateName(
  states: WorkflowStateResponse[],
  name: string,
  exceptId?: UUID,
): boolean {
  const key = name.trim().toLowerCase();
  return states.some((state) => state.id !== exceptId && state.name.toLowerCase() === key);
}

export function transitionOptions(
  states: WorkflowStateResponse[],
  transitions: WorkflowTransition[],
  selectedId: UUID,
  direction: TransitionDirection,
): TransitionOption[] {
  return states
    .filter((state) => state.id !== selectedId)
    .map((state) => {
      const transition =
        direction === 'outgoing'
          ? { from: selectedId, to: state.id }
          : { from: state.id, to: selectedId };
      return { state, transition, checked: includes(transitions, transition) };
    });
}

export function toggleTransition(
  transitions: WorkflowTransition[],
  transition: WorkflowTransition,
): WorkflowTransition[] {
  return includes(transitions, transition)
    ? transitions.filter((t) => !sameTransition(t, transition))
    : [...transitions, transition];
}

function includes(transitions: WorkflowTransition[], transition: WorkflowTransition): boolean {
  return transitions.some((t) => sameTransition(t, transition));
}

function sameTransition(a: WorkflowTransition, b: WorkflowTransition): boolean {
  return a.from === b.from && a.to === b.to;
}
