import { UUID } from 'app/core/api/models/uuid';
import { WorkflowStateResponse } from 'app/modules/taskdule/api/generated';
import { stateNameError } from 'app/modules/taskdule/pages/workflow-state-create/workflow-state-create.utils';

describe('workflow-state-create utils', () => {
  const doing: WorkflowStateResponse = {
    id: 'doing-id' as UUID,
    name: 'Doing',
    initialState: false,
    finalState: false,
    taskCount: 0,
  };

  describe('stateNameError', () => {
    it('should require a name', () => {
      expect(stateNameError([doing], '')).toBe('name-required');
    });

    it('should require a name that is not only spaces', () => {
      expect(stateNameError([doing], '   ')).toBe('name-required');
    });

    it('should not allow the name of another state, ignoring case and spaces', () => {
      expect(stateNameError([doing], ' doing ')).toBe('duplicate-name');
    });

    it('should accept a new name', () => {
      expect(stateNameError([doing], 'Review')).toBeUndefined();
    });
  });
});
