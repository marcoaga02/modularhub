import { UUID } from 'app/core/api/models/uuid';
import { WorkflowStateResponse, WorkflowTransition } from 'app/modules/taskdule/api/generated';
import { connectedStates } from 'app/modules/taskdule/pages/workflow-state-view/workflow-state-view.utils';

describe('workflow state view utils', () => {
  function stateWith(
    name: string,
    initialState = false,
    finalState = false,
  ): WorkflowStateResponse {
    return { id: `${name}-id` as UUID, name, initialState, finalState, taskCount: 0 };
  }

  const todo = stateWith('To do', true);
  const doing = stateWith('Doing');
  const review = stateWith('Review');
  const done = stateWith('Done', false, true);
  const states = [todo, doing, review, done];

  const todoToDoing: WorkflowTransition = { from: todo.id, to: doing.id };
  const doingToReview: WorkflowTransition = { from: doing.id, to: review.id };
  const reviewToDoing: WorkflowTransition = { from: review.id, to: doing.id };
  const doingToDone: WorkflowTransition = { from: doing.id, to: done.id };

  describe('connectedStates', () => {
    const transitions = [todoToDoing, doingToReview, reviewToDoing, doingToDone];

    it('should return the targets of the state in the workflow order', () => {
      expect(connectedStates(states, transitions, doing.id, 'outgoing')).toEqual([review, done]);
    });

    it('should return the sources of the state in the workflow order', () => {
      expect(connectedStates(states, transitions, doing.id, 'incoming')).toEqual([todo, review]);
    });

    it('should return nothing when the state has no transitions in that direction', () => {
      expect(connectedStates(states, transitions, done.id, 'outgoing')).toEqual([]);
    });
  });
});
