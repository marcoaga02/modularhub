import { FormBuilder } from '@angular/forms';
import { Language, RoleTranslation } from 'app/core/api/generated';
import {
  createRoleTextsGroup,
  toRoleTexts,
  toRoleTranslations,
} from 'app/core/components/role-texts/role-texts.utils';

describe('role texts utils', () => {
  const en: RoleTranslation = {
    language: Language.En,
    name: 'Operators',
    description: 'Daily operations',
  };
  const it_: RoleTranslation = {
    language: Language.It,
    name: 'Operatori',
    description: 'Operazioni quotidiane',
  };
  const texts = {
    en: { name: 'Operators', description: 'Daily operations' },
    it: { name: 'Operatori', description: 'Operazioni quotidiane' },
  };

  describe('createRoleTextsGroup', () => {
    it('should require the name and the description in every language', () => {
      const group = createRoleTextsGroup(new FormBuilder().nonNullable);
      expect(group.valid).toBe(false);

      group.setValue(texts);
      expect(group.valid).toBe(true);

      group.patchValue({ it: { description: '' } });
      expect(group.valid).toBe(false);
    });
  });

  describe('toRoleTexts', () => {
    it('should map the translations to the texts of every language', () => {
      expect(toRoleTexts([it_, en])).toEqual(texts);
    });

    it('should leave empty the texts of a missing language', () => {
      expect(toRoleTexts([en])).toEqual({ en: texts.en, it: { name: '', description: '' } });
    });
  });

  describe('toRoleTranslations', () => {
    it('should return a translation for every language', () => {
      expect(toRoleTranslations(texts)).toEqual([en, it_]);
    });
  });
});
