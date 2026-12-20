import { UUID } from 'app/core/api/models/uuid';
import { WorkflowStateResponse, WorkflowTransition } from 'app/modules/taskdule/api/generated';
import {
  TransitionDirection,
  transitionOptions,
} from 'app/modules/taskdule/pages/project-workflow/project-workflow.utils';

export function connectedStates(
  states: WorkflowStateResponse[],
  transitions: WorkflowTransition[],
  selectedId: UUID,
  direction: TransitionDirection,
): WorkflowStateResponse[] {
  return transitionOptions(states, transitions, selectedId, direction)
    .filter((option) => option.checked)
    .map((option) => option.state);
}
