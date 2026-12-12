import { Language, RoleTranslation } from 'app/core/api/generated';
import { getRoleName, getRoleTranslation } from 'app/core/utils/functions/role-name.utils';

describe('role name', () => {
  const english: RoleTranslation = {
    language: Language.En,
    name: 'Operators',
    description: 'Front office',
  };
  const italian: RoleTranslation = {
    language: Language.It,
    name: 'Operatori',
    description: 'Operatori description',
  };

  describe('getRoleTranslation', () => {
    it('should return the translation in the given language', () => {
      expect(getRoleTranslation({ translations: [english, italian] }, Language.It)).toBe(italian);
    });

    it('should fall back to the default language when the given one is missing', () => {
      expect(getRoleTranslation({ translations: [italian, english] }, 'fr')).toBe(english);
    });

    it('should fall back to the first translation when the default language is missing too', () => {
      expect(getRoleTranslation({ translations: [italian] }, 'fr')).toBe(italian);
    });

    it('should return undefined when the role has no translations', () => {
      expect(getRoleTranslation({ translations: [] }, Language.En)).toBeUndefined();
    });
  });

  describe('getRoleName', () => {
    it('should return the name in the given language', () => {
      expect(getRoleName({ translations: [english, italian] }, Language.It)).toBe('Operatori');
    });

    it('should return an empty name when the role has no translations', () => {
      expect(getRoleName({ translations: [] }, Language.En)).toBe('');
    });
  });
});
