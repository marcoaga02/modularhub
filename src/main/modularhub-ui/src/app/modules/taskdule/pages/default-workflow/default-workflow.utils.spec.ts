import { Language } from 'app/core/api/generated';
import { UUID } from 'app/core/api/models/uuid';
import { DefaultWorkflowStateResponse } from 'app/modules/taskdule/api/generated';
import {
  defaultStateRequest,
  orderedLike,
  sameStateNames,
  shownNameErrors,
  stateNamesErrors,
  toLocalizedState,
  toLocalizedStates,
  toStateNames,
  toTranslations,
} from 'app/modules/taskdule/pages/default-workflow/default-workflow.utils';

describe('default workflow utils', () => {
  const todo = stateWith('To do', 'Da fare', true);
  const done = stateWith('Done', 'Fatto', false, true);

  function stateWith(
    en: string,
    it: string,
    initialState = false,
    finalState = false,
  ): DefaultWorkflowStateResponse {
    return {
      id: `${en}-id` as UUID,
      translations: [
        { language: Language.En, name: en },
        { language: Language.It, name: it },
      ],
      initialState,
      finalState,
    };
  }

  describe('toLocalizedState', () => {
    it('should keep the state with the name in the given language and no tasks', () => {
      expect(toLocalizedState(todo, Language.It)).toEqual({
        id: todo.id,
        name: 'Da fare',
        initialState: true,
        finalState: false,
        taskCount: 0,
      });
    });

    it('should leave the name empty when the state has no translations', () => {
      expect(toLocalizedState({ ...todo, translations: [] }, Language.It).name).toBe('');
    });
  });

  describe('toLocalizedStates', () => {
    it('should keep the order of the states', () => {
      expect(toLocalizedStates([done, todo], Language.En).map((state) => state.name)).toEqual([
        'Done',
        'To do',
      ]);
    });
  });

  describe('toStateNames', () => {
    it('should map the translations to a name for every language', () => {
      expect(toStateNames(todo.translations)).toEqual({ en: 'To do', it: 'Da fare' });
    });

    it('should leave empty the languages without a translation', () => {
      expect(toStateNames([])).toEqual({ en: '', it: '' });
    });
  });

  describe('toTranslations', () => {
    it('should map the names to trimmed translations', () => {
      expect(toTranslations({ en: ' Review ', it: 'Revisione' })).toEqual([
        { language: Language.En, name: 'Review' },
        { language: Language.It, name: 'Revisione' },
      ]);
    });
  });

  describe('sameStateNames', () => {
    it('should ignore the spaces around the names', () => {
      expect(sameStateNames({ en: 'Done', it: 'Fatto' }, { en: ' Done ', it: 'Fatto' })).toBe(true);
    });

    it('should find a different name in any language', () => {
      expect(sameStateNames({ en: 'Done', it: 'Fatto' }, { en: 'Done', it: 'Finito' })).toBe(false);
    });
  });

  describe('stateNamesErrors', () => {
    it('should require a name in every language', () => {
      expect(stateNamesErrors([todo], { en: 'Review', it: '  ' })).toEqual({
        it: 'name-required',
      });
    });

    it('should not allow the name of another state in the same language ignoring case', () => {
      expect(stateNamesErrors([todo, done], { en: ' done ', it: 'Revisione' })).toEqual({
        en: 'duplicate-name',
      });
    });

    it('should allow the name of another state in another language', () => {
      expect(stateNamesErrors([todo], { en: 'Da fare', it: 'To do' })).toEqual({});
    });

    it('should allow the state to keep its own names', () => {
      expect(stateNamesErrors([todo, done], { en: 'To do', it: 'Da fare' }, todo.id)).toEqual({});
    });
  });

  describe('shownNameErrors', () => {
    const errors = { en: 'name-required', it: 'duplicate-name' } as const;

    it('should show only the duplicate names before submitting', () => {
      expect(shownNameErrors(errors, false)).toEqual({ it: 'duplicate-name' });
    });

    it('should show all the errors once submitted', () => {
      expect(shownNameErrors(errors, true)).toEqual(errors);
    });
  });

  describe('defaultStateRequest', () => {
    it('should keep the data of the state that does not change', () => {
      expect(defaultStateRequest(done, { initialState: true })).toEqual({
        translations: done.translations,
        initialState: true,
        finalState: true,
      });
    });
  });

  describe('orderedLike', () => {
    it('should order the states like the given ones', () => {
      expect(orderedLike([todo, done], [{ id: done.id }, { id: todo.id }])).toEqual([done, todo]);
    });
  });
});
