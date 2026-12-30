import {
  TaskDetailResponse,
  TaskStateResponse,
  TaskUserResponse,
  WorkflowResponse,
} from 'app/modules/taskdule/api/generated';
import { connectedStates } from 'app/modules/taskdule/pages/workflow-state-view/workflow-state-view.utils';

export interface TaskAuditEntry {
  action: 'created' | 'updated';
  on: string;
  by?: TaskUserResponse;
}

/** The current state first, then the ones it can move to. */
export function selectableStates(
  { states, transitions }: WorkflowResponse,
  current: TaskStateResponse,
): TaskStateResponse[] {
  return [current, ...connectedStates(states, transitions, current.id, 'outgoing')];
}

/** The people with the assignee, added at the start when missing. */
export function withAssignee(
  people: TaskUserResponse[],
  assignee: TaskUserResponse | undefined,
): TaskUserResponse[] {
  return !assignee || people.some(({ userId }) => userId === assignee.userId)
    ? people
    : [assignee, ...people];
}

/** Creation and last update of the task; a new task has the same date for both. */
export function taskAudit({
  createdOn,
  createdBy,
  updatedOn,
  updatedBy,
}: TaskDetailResponse): TaskAuditEntry[] {
  const created: TaskAuditEntry = { action: 'created', on: createdOn, by: createdBy };

  return updatedOn && updatedOn !== createdOn
    ? [created, { action: 'updated', on: updatedOn, by: updatedBy }]
    : [created];
}
