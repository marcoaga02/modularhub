import { AbstractControl, ValidationErrors } from '@angular/forms';

type ArrayKeys<T> = { [K in keyof T]: T[K] extends readonly string[] ? K : never }[keyof T];

/**
 * Serializes a form value to compare it with a later one. The listed arrays are sorted first, so
 * their order does not count as a change.
 */
export function formSnapshot<T extends object>(value: T, unorderedArrays: ArrayKeys<T>[]): string {
  const unordered: readonly PropertyKey[] = unorderedArrays;
  return JSON.stringify(
    Object.fromEntries(
      Object.entries(value).map(([key, field]) => [
        key,
        unordered.includes(key) && Array.isArray(field)
          ? [...field].sort((a: string, b: string) => a.localeCompare(b))
          : field,
      ]),
    ),
  );
}

/** Form validator that reports `required` also when the text contains only spaces. */
export function requiredText(control: AbstractControl<string>): ValidationErrors | null {
  return control.value.trim() ? null : { required: true };
}

export function scrollToFirstInvalid(container: HTMLElement) {
  container
    .querySelector('.ng-invalid:not(:has(.ng-invalid))')
    ?.scrollIntoView({ block: 'center', behavior: 'smooth' });
}
