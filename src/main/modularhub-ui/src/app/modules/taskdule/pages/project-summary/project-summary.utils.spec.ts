import { UUID } from 'app/core/api/models/uuid';
import { ProjectMemberResponse, WorkflowStateResponse } from 'app/modules/taskdule/api/generated';
import { projectSummary } from 'app/modules/taskdule/pages/project-summary/project-summary.utils';
import { MEMBER_ROLE } from 'app/modules/taskdule/utils/testing/project-role.fixtures';

describe('project summary utils', () => {
  function stateWith(name: string, taskCount: number, finalState = false): WorkflowStateResponse {
    return { id: `${name}-id` as UUID, name, initialState: false, finalState, taskCount };
  }

  const mario: ProjectMemberResponse = {
    userId: 'mario-id' as UUID,
    firstname: 'Mario',
    lastname: 'Rossi',
    username: 'mario',
    role: MEMBER_ROLE,
  };

  describe('projectSummary', () => {
    it('should count as closed the tasks of every final state', () => {
      const states = [
        stateWith('To do', 4),
        stateWith('Doing', 2),
        stateWith('Done', 5, true),
        stateWith('Cancelled', 1, true),
      ];

      expect(projectSummary(states, [mario])).toEqual({
        tasks: 12,
        closedTasks: 6,
        members: 1,
        states: 4,
      });
    });

    it('should count no tasks in a new project', () => {
      const states = [stateWith('To do', 0), stateWith('Done', 0, true)];

      expect(projectSummary(states, [mario])).toEqual({
        tasks: 0,
        closedTasks: 0,
        members: 1,
        states: 2,
      });
    });
  });
});
