import { ProjectMemberResponse, WorkflowStateResponse } from 'app/modules/taskdule/api/generated';

export interface ProjectSummary {
  tasks: number;
  closedTasks: number;
  members: number;
  states: number;
}

export function projectSummary(
  states: WorkflowStateResponse[],
  members: ProjectMemberResponse[],
): ProjectSummary {
  return {
    tasks: countTasks(states),
    closedTasks: countTasks(states.filter((state) => state.finalState)),
    members: members.length,
    states: states.length,
  };
}

function countTasks(states: WorkflowStateResponse[]): number {
  return states.reduce((total, state) => total + state.taskCount, 0);
}
