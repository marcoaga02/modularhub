import { WorkflowStateResponse } from 'app/modules/taskdule/api/generated';
import { isDuplicateName } from 'app/modules/taskdule/pages/project-workflow/project-workflow.utils';

export type StateNameError = 'name-required' | 'duplicate-name';

export function stateNameError(
  states: WorkflowStateResponse[],
  name: string,
): StateNameError | undefined {
  if (!name.trim()) {
    return 'name-required';
  }
  return isDuplicateName(states, name) ? 'duplicate-name' : undefined;
}
