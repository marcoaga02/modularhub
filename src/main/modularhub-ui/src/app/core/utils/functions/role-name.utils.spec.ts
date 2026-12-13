import { Language, RoleTranslation } from 'app/core/api/generated';
import {
  compareRoles,
  getRoleName,
  getRoleTranslation,
  SortableRole,
} from 'app/core/utils/functions/role-name.utils';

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

  describe('compareRoles', () => {
    function sorted(roles: SortableRole[], language: string): string[] {
      return [...roles].sort(compareRoles(language)).map((role) => role.label);
    }

    it('should put the system roles before the others', () => {
      const roles = [
        { system: false, label: 'Auditors' },
        { system: true, label: 'Users' },
      ];

      expect(sorted(roles, Language.En)).toEqual(['Users', 'Auditors']);
    });

    it('should order the roles of the same kind by label', () => {
      const roles = [
        { system: false, label: 'Operators' },
        { system: false, label: 'Auditors' },
        { system: true, label: 'Users' },
        { system: true, label: 'Administrators' },
      ];

      expect(sorted(roles, Language.En)).toEqual([
        'Administrators',
        'Users',
        'Auditors',
        'Operators',
      ]);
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
