import { UUID } from 'app/core/api/models/uuid';
import { WorkflowStateResponse } from 'app/modules/taskdule/api/generated';
import {
  deleteBlockedReason,
  finalSwitchRule,
  initialSwitchRule,
  renamedTo,
  stateRequest,
} from 'app/modules/taskdule/pages/workflow-state-editor/workflow-state-editor.utils';

describe('workflow state editor utils', () => {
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
  const cancelled = stateWith('Cancelled', false, true);
  const states = [todo, doing, review, done];

  describe('renamedTo', () => {
    it('should return the typed name without surrounding spaces', () => {
      expect(renamedTo('Doing', '  In progress ')).toBe('In progress');
    });

    it('should return a name that only changes the case', () => {
      expect(renamedTo('doing', 'Doing')).toBe('Doing');
    });

    it('should return nothing when the name does not change', () => {
      expect(renamedTo('Doing', ' Doing ')).toBeUndefined();
    });

    it('should return nothing when the typed name is blank', () => {
      expect(renamedTo('Doing', '   ')).toBeUndefined();
    });
  });

  describe('stateRequest', () => {
    it('should copy name and flags of the state without its id', () => {
      expect(stateRequest(done, {})).toEqual({
        name: 'Done',
        initialState: false,
        finalState: true,
      });
    });

    it('should apply the changes over the state', () => {
      expect(stateRequest(doing, { name: 'In progress', finalState: true })).toEqual({
        name: 'In progress',
        initialState: false,
        finalState: true,
      });
    });
  });

  describe('initialSwitchRule', () => {
    it('should not allow to remove the initial flag', () => {
      expect(initialSwitchRule(todo)).toEqual({ disabled: true, hint: 'initial-locked' });
    });

    it('should not allow a final state to become initial', () => {
      expect(initialSwitchRule(done)).toEqual({ disabled: true, hint: 'final-not-initial' });
    });

    it('should allow any other state to become initial', () => {
      expect(initialSwitchRule(doing)).toEqual({ disabled: false, hint: 'initial' });
    });
  });

  describe('finalSwitchRule', () => {
    it('should not allow the initial state to become final', () => {
      expect(finalSwitchRule(todo, states)).toEqual({ disabled: true, hint: 'initial-not-final' });
    });

    it('should not allow to remove the final flag from the only final state', () => {
      expect(finalSwitchRule(done, states)).toEqual({ disabled: true, hint: 'last-final' });
    });

    it('should allow to remove the final flag when there is another final state', () => {
      expect(finalSwitchRule(done, [...states, cancelled])).toEqual({
        disabled: false,
        hint: 'final',
      });
    });

    it('should allow any other state to become final', () => {
      expect(finalSwitchRule(doing, states)).toEqual({ disabled: false, hint: 'final' });
    });
  });

  describe('deleteBlockedReason', () => {
    it('should not allow to delete the initial state', () => {
      expect(deleteBlockedReason(todo, states)).toBe('initial');
    });

    it('should not allow to delete the only final state', () => {
      expect(deleteBlockedReason(done, states)).toBe('last-final');
    });

    it('should allow to delete a final state when there is another one', () => {
      expect(deleteBlockedReason(done, [...states, cancelled])).toBeUndefined();
    });

    it('should allow to delete a state neither initial nor final', () => {
      expect(deleteBlockedReason(doing, states)).toBeUndefined();
    });
  });
});
