import { FormControl, FormGroup, NonNullableFormBuilder, Validators } from '@angular/forms';
import { RoleTranslation } from 'app/core/api/generated';
import { LANGUAGES } from 'app/core/utils/constants/languages';
import { requiredText } from 'app/core/utils/functions/form.utils';

export const ROLE_TEXT_MAX_LENGTHS = {
  name: 60,
  description: 500,
};

export interface RoleTextValue {
  name: string;
  description: string;
}

export type RoleTextsGroup = FormGroup<
  Record<string, FormGroup<{ name: FormControl<string>; description: FormControl<string> }>>
>;

/** Form group with the required name and description of a role for every supported language. */
export function createRoleTextsGroup(formBuilder: NonNullableFormBuilder): RoleTextsGroup {
  return formBuilder.group(
    Object.fromEntries(
      LANGUAGES.map((language) => [
        language,
        formBuilder.group({
          name: ['', [requiredText, Validators.maxLength(ROLE_TEXT_MAX_LENGTHS.name)]],
          description: [
            '',
            [requiredText, Validators.maxLength(ROLE_TEXT_MAX_LENGTHS.description)],
          ],
        }),
      ]),
    ),
  );
}

/** Texts with one entry per supported language; missing translations become empty fields. */
export function toRoleTexts(translations: RoleTranslation[]): Record<string, RoleTextValue> {
  return Object.fromEntries(
    LANGUAGES.map((language) => {
      const translation = translations.find((t) => t.language === language);
      return [
        language,
        { name: translation?.name ?? '', description: translation?.description ?? '' },
      ];
    }),
  );
}

export function toRoleTranslations(texts: Record<string, RoleTextValue>): RoleTranslation[] {
  return LANGUAGES.map((language) => ({ language, ...texts[language] }));
}
