import { UUID } from 'app/core/api/models/uuid';
import { WorkflowStateResponse } from 'app/modules/taskdule/api/generated';
import {
  targetStates,
  transitionCount,
} from 'app/modules/taskdule/pages/workflow-state-delete/workflow-state-delete.utils';

describe('workflow-state-delete utils', () => {
  function stateWith(name: string): WorkflowStateResponse {
    return { id: `${name}-id` as UUID, name, initialState: false, finalState: false, taskCount: 0 };
  }

  const todo = stateWith('To do');
  const doing = stateWith('Doing');
  const done = stateWith('Done');

  describe('targetStates', () => {
    it('should keep the other states in their order', () => {
      expect(targetStates([todo, doing, done], doing.id)).toEqual([todo, done]);
    });
  });

  describe('transitionCount', () => {
    it('should count the transitions from and to the state', () => {
      const transitions = [
        { from: todo.id, to: doing.id },
        { from: doing.id, to: done.id },
        { from: done.id, to: doing.id },
        { from: todo.id, to: done.id },
      ];

      expect(transitionCount(transitions, doing.id)).toBe(3);
    });

    it('should be zero when the state has no transitions', () => {
      expect(transitionCount([{ from: todo.id, to: done.id }], doing.id)).toBe(0);
    });
  });
});
