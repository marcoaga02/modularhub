import { AbstractControl, ValidationErrors } from '@angular/forms';
import { ProjectCreateRequest, ProjectUpdateRequest } from 'app/modules/taskflow/api/generated';

export const PROJECT_CODE_MAX_LENGTH = 10;

export interface ProjectFormValue {
  name: string;
  code: string;
  description: string;
}

/**
 * Form validator that reports in `projectCode` the first rule broken by a non empty code:
 * `min-length`, `start` (not a letter) or `characters` (other than letters, digits and `_`).
 */
export function projectCodeValidator(control: AbstractControl<string>): ValidationErrors | null {
  const code = control.value;
  if (!code) {
    return null;
  }

  if (code.length < 2) {
    return { projectCode: 'min-length' };
  }

  if (!/^[A-Z]/.test(code)) {
    return { projectCode: 'start' };
  }

  return /^[A-Z0-9_]+$/.test(code) ? null : { projectCode: 'characters' };
}

/** The code as the user can type it: upper case and without spaces. */
export function toProjectCode(text: string): string {
  return text.toUpperCase().replace(/\s/g, '');
}

/**
 * Code suggested for a project name: the initials of its words, or the first three characters of
 * a single word, without accents and symbols and starting with a letter.
 */
export function suggestProjectCode(name: string): string {
  const words = name
    .normalize('NFD')
    .replace(/\p{Diacritic}/gu, '')
    .toUpperCase()
    .split(/[^A-Z0-9]+/)
    .filter(Boolean);
  const [code, maxLength] =
    words.length > 1
      ? [words.map((word) => word.charAt(0)).join(''), PROJECT_CODE_MAX_LENGTH]
      : [words[0] ?? '', 3];

  return code.replace(/^\d+/, '').slice(0, maxLength);
}

export function toProjectUpdateRequest(value: ProjectFormValue): ProjectUpdateRequest {
  return {
    name: value.name.trim(),
    description: value.description.trim() || undefined,
  };
}

export function toProjectCreateRequest(value: ProjectFormValue): ProjectCreateRequest {
  return { ...toProjectUpdateRequest(value), code: value.code };
}
