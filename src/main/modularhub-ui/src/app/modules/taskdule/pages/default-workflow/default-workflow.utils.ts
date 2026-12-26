import { Language } from 'app/core/api/generated';
import { UUID } from 'app/core/api/models/uuid';
import { LANGUAGES } from 'app/core/utils/constants/languages';
import { getTranslation } from 'app/core/utils/functions/language.utils';
import {
  DefaultWorkflowStateRequest,
  DefaultWorkflowStateResponse,
  DefaultWorkflowStateTranslation,
  WorkflowStateResponse,
} from 'app/modules/taskdule/api/generated';
import { StateNameError } from 'app/modules/taskdule/pages/workflow-state-create/workflow-state-create.utils';

export type StateNames = Record<Language, string>;

export type StateNamesErrors = Partial<Record<Language, StateNameError>>;

export function toLocalizedState(
  state: DefaultWorkflowStateResponse,
  language: string,
): WorkflowStateResponse {
  return {
    id: state.id,
    name: getTranslation(state.translations, language)?.name ?? '',
    initialState: state.initialState,
    finalState: state.finalState,
    taskCount: 0,
  };
}

export function toLocalizedStates(
  states: DefaultWorkflowStateResponse[],
  language: string,
): WorkflowStateResponse[] {
  return states.map((state) => toLocalizedState(state, language));
}

export function toStateNames(translations: DefaultWorkflowStateTranslation[]): StateNames {
  return Object.fromEntries(
    LANGUAGES.map((language) => [
      language,
      translations.find((translation) => translation.language === language)?.name ?? '',
    ]),
  ) as StateNames;
}

export function toTranslations(names: StateNames): DefaultWorkflowStateTranslation[] {
  return LANGUAGES.map((language) => ({ language, name: names[language].trim() }));
}

export function sameStateNames(a: StateNames, b: StateNames): boolean {
  return LANGUAGES.every((language) => a[language].trim() === b[language].trim());
}

export function stateNamesErrors(
  states: DefaultWorkflowStateResponse[],
  names: StateNames,
  exceptId?: UUID,
): StateNamesErrors {
  return Object.fromEntries(
    LANGUAGES.flatMap((language) => {
      const error = nameError(states, language, names[language], exceptId);
      return error ? [[language, error]] : [];
    }),
  );
}

export function shownNameErrors(errors: StateNamesErrors, submitted: boolean): StateNamesErrors {
  return submitted
    ? errors
    : Object.fromEntries(Object.entries(errors).filter(([, error]) => error === 'duplicate-name'));
}

export function defaultStateRequest(
  state: DefaultWorkflowStateResponse,
  changes: Partial<DefaultWorkflowStateRequest>,
): DefaultWorkflowStateRequest {
  return {
    translations: state.translations,
    initialState: state.initialState,
    finalState: state.finalState,
    ...changes,
  };
}

export function orderedLike<S extends { id: UUID }>(states: S[], ordered: { id: UUID }[]): S[] {
  return ordered.flatMap(({ id }) => states.filter((state) => state.id === id));
}

function nameError(
  states: DefaultWorkflowStateResponse[],
  language: Language,
  name: string,
  exceptId?: UUID,
): StateNameError | undefined {
  const key = name.trim().toLowerCase();
  if (!key) {
    return 'name-required';
  }
  const duplicate = states.some(
    (state) =>
      state.id !== exceptId &&
      state.translations.some(
        (translation) =>
          translation.language === language && translation.name.toLowerCase() === key,
      ),
  );
  return duplicate ? 'duplicate-name' : undefined;
}
