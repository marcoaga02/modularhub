import { UUID } from 'app/core/api/models/uuid';
import { WorkflowStateResponse, WorkflowTransition } from 'app/modules/taskdule/api/generated';
import {
  isDuplicateName,
  shownState,
  stateTransitions,
  toggleTransition,
  transitionOptions,
} from 'app/modules/taskdule/pages/project-workflow/project-workflow.utils';

describe('project workflow utils', () => {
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

  describe('stateTransitions', () => {
    it('should not warn about a state with incoming and outgoing transitions', () => {
      const summary = stateTransitions(doing, [todoToDoing, doingToReview, doingToDone]);

      expect(summary).toEqual({ state: doing, unreachable: false, deadEnd: false });
    });

    it('should mark as unreachable a state without incoming transitions', () => {
      expect(stateTransitions(review, [todoToDoing]).unreachable).toBe(true);
    });

    it('should never mark the initial state as unreachable', () => {
      expect(stateTransitions(todo, []).unreachable).toBe(false);
    });

    it('should mark as dead end a state without outgoing transitions', () => {
      expect(stateTransitions(review, [doingToReview]).deadEnd).toBe(true);
    });

    it('should never mark a final state as dead end', () => {
      expect(stateTransitions(done, [doingToDone]).deadEnd).toBe(false);
    });
  });

  describe('shownState', () => {
    it('should return the selected state', () => {
      expect(shownState(states, review.id)).toBe(review);
    });

    it('should return the initial state when none is selected', () => {
      expect(shownState(states, null)).toBe(todo);
    });

    it('should return the initial state when the selected one no longer exists', () => {
      expect(shownState(states, 'deleted-id' as UUID)).toBe(todo);
    });
  });

  describe('isDuplicateName', () => {
    it('should find a state with the same name ignoring case and surrounding spaces', () => {
      expect(isDuplicateName(states, '  dOiNg ')).toBe(true);
    });

    it('should not find a duplicate for a new name', () => {
      expect(isDuplicateName(states, 'Blocked')).toBe(false);
    });

    it('should ignore the state being renamed', () => {
      expect(isDuplicateName(states, 'doing', doing.id)).toBe(false);
    });
  });

  describe('transitionOptions', () => {
    it('should offer every other state as target, checked when the transition exists', () => {
      const options = transitionOptions(states, [doingToReview, todoToDoing], doing.id, 'outgoing');

      expect(options).toEqual([
        { state: todo, transition: { from: doing.id, to: todo.id }, checked: false },
        { state: review, transition: doingToReview, checked: true },
        { state: done, transition: doingToDone, checked: false },
      ]);
    });

    it('should offer every other state as source, checked when the transition exists', () => {
      const options = transitionOptions(states, [doingToReview, todoToDoing], doing.id, 'incoming');

      expect(options).toEqual([
        { state: todo, transition: todoToDoing, checked: true },
        { state: review, transition: reviewToDoing, checked: false },
        { state: done, transition: { from: done.id, to: doing.id }, checked: false },
      ]);
    });
  });

  describe('toggleTransition', () => {
    it('should add a missing transition', () => {
      expect(toggleTransition([todoToDoing], doingToDone)).toEqual([todoToDoing, doingToDone]);
    });

    it('should remove an existing transition, even when it is a different object', () => {
      expect(toggleTransition([todoToDoing, doingToDone], { ...doingToDone })).toEqual([
        todoToDoing,
      ]);
    });

    it('should not confuse a transition with its reverse', () => {
      expect(toggleTransition([doingToReview], reviewToDoing)).toEqual([
        doingToReview,
        reviewToDoing,
      ]);
    });
  });
});
