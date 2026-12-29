import {
  TaskResponse,
  WorkflowResponse,
  WorkflowStateResponse,
} from 'app/modules/taskdule/api/generated';
import { selectableStates } from 'app/modules/taskdule/pages/task-detail/task-detail.utils';

export interface BoardColumn {
  state: WorkflowStateResponse;
  tasks: TaskResponse[];
  reachable: boolean;
}

/** One column per state, with its tasks in their order; all reachable when no task is being dragged. */
export function boardColumns(
  workflow: WorkflowResponse,
  tasks: TaskResponse[],
  dragged: TaskResponse | null,
): BoardColumn[] {
  const reachable = dragged ? selectableStates(workflow, dragged.state) : workflow.states;

  return workflow.states.map((state) => ({
    state,
    tasks: tasks.filter((task) => task.state.id === state.id),
    reachable: reachable.some(({ id }) => id === state.id),
  }));
}
