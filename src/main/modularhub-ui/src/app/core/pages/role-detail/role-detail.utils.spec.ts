import { Language, PermissionGroup, RoleResponse } from 'app/core/api/generated';
import { UUID } from 'app/core/api/models/uuid';
import {
  deleteBlockedReason,
  languagesCurrentFirst,
  RoleFormValue,
  summarizeSelection,
  toggleGroup,
  toRoleFormValue,
  toRoleRequest,
  visibleGroups,
} from 'app/core/pages/role-detail/role-detail.utils';

describe('role detail utils', () => {
  const core: PermissionGroup = {
    namespace: 'CORE',
    icon: 'pi pi-server',
    permissions: ['ROLE_MANAGEMENT'],
  };
  const userManagement: PermissionGroup = {
    namespace: 'USER_MANAGEMENT',
    icon: 'pi pi-user',
    permissions: ['USER_READ', 'USER_CREATE', 'USER_DELETE'],
  };
  const catalog = [core, userManagement];

  const operators: RoleResponse = {
    id: 'operators-id' as UUID,
    namespace: 'USER_MANAGEMENT',
    system: false,
    translations: [
      { language: Language.En, name: 'Operators', description: 'Daily operations' },
      { language: Language.It, name: 'Operatori', description: 'Operazioni quotidiane' },
    ],
    permissions: ['USER_READ'],
    userCount: 0,
  };

  describe('visibleGroups', () => {
    it('should show every group to the admin role', () => {
      expect(visibleGroups(catalog, { code: 'ADMIN' }, 'CORE')).toEqual(catalog);
    });

    it('should show only the group of the scope to a custom role', () => {
      expect(visibleGroups(catalog, {}, 'USER_MANAGEMENT')).toEqual([userManagement]);
    });

    it('should show only the group of the scope to another system role', () => {
      expect(visibleGroups(catalog, { code: 'CORE' }, 'CORE')).toEqual([core]);
    });

    it('should show only the group of the chosen scope to a new role', () => {
      expect(visibleGroups(catalog, null, 'CORE')).toEqual([core]);
    });

    it('should show no group until a scope is chosen', () => {
      expect(visibleGroups(catalog, null, '')).toEqual([]);
    });

    it('should show no group for a scope missing from the catalog', () => {
      expect(visibleGroups(catalog, {}, 'UNKNOWN')).toEqual([]);
    });
  });

  describe('summarizeSelection', () => {
    it('should count the selected permissions of every group and in total', () => {
      expect(summarizeSelection(catalog, ['ROLE_MANAGEMENT', 'USER_READ', 'USER_DELETE'])).toEqual({
        perGroup: { CORE: 1, USER_MANAGEMENT: 2 },
        selected: 3,
        total: 4,
      });
    });

    it('should ignore the permissions outside the given groups', () => {
      expect(summarizeSelection([userManagement], ['ROLE_MANAGEMENT', 'USER_READ'])).toEqual({
        perGroup: { USER_MANAGEMENT: 1 },
        selected: 1,
        total: 3,
      });
    });

    it('should count zero when nothing is selected', () => {
      expect(summarizeSelection(catalog, [])).toEqual({
        perGroup: { CORE: 0, USER_MANAGEMENT: 0 },
        selected: 0,
        total: 4,
      });
    });

    it('should count nothing without groups', () => {
      expect(summarizeSelection([], ['USER_READ'])).toEqual({
        perGroup: {},
        selected: 0,
        total: 0,
      });
    });
  });

  describe('toggleGroup', () => {
    it('should select every permission of a partially selected group', () => {
      expect(toggleGroup(['USER_READ'], userManagement)).toEqual([
        'USER_READ',
        'USER_CREATE',
        'USER_DELETE',
      ]);
    });

    it('should select every permission of a group with nothing selected', () => {
      expect(toggleGroup([], userManagement)).toEqual(['USER_READ', 'USER_CREATE', 'USER_DELETE']);
    });

    it('should deselect every permission of a fully selected group', () => {
      expect(toggleGroup(['USER_DELETE', 'USER_READ', 'USER_CREATE'], userManagement)).toEqual([]);
    });

    it('should keep the permissions of the other groups', () => {
      expect(toggleGroup(['ROLE_MANAGEMENT', 'USER_READ'], userManagement)).toEqual([
        'ROLE_MANAGEMENT',
        'USER_READ',
        'USER_CREATE',
        'USER_DELETE',
      ]);
      expect(
        toggleGroup(['ROLE_MANAGEMENT', 'USER_READ', 'USER_CREATE', 'USER_DELETE'], userManagement),
      ).toEqual(['ROLE_MANAGEMENT']);
    });

    it('should not modify the given permissions', () => {
      const permissions = ['USER_READ'];

      toggleGroup(permissions, userManagement);

      expect(permissions).toEqual(['USER_READ']);
    });
  });

  describe('deleteBlockedReason', () => {
    it('should allow to delete a role assigned to no user', () => {
      expect(deleteBlockedReason({ userCount: 0 })).toBeUndefined();
    });

    it('should block the deletion of a role assigned to users', () => {
      expect(deleteBlockedReason({ userCount: 1 })).toBe('in-use');
    });
  });

  describe('languagesCurrentFirst', () => {
    it('should put the current language first', () => {
      expect(languagesCurrentFirst([Language.En, Language.It], 'it')).toEqual([
        Language.It,
        Language.En,
      ]);
    });

    it('should keep the order when the current language is already first', () => {
      expect(languagesCurrentFirst([Language.En, Language.It], 'en')).toEqual([
        Language.En,
        Language.It,
      ]);
    });

    it('should keep the order for an unknown language', () => {
      expect(languagesCurrentFirst([Language.En, Language.It], 'fr')).toEqual([
        Language.En,
        Language.It,
      ]);
    });

    it('should not modify the given languages', () => {
      const languages = [Language.En, Language.It];

      languagesCurrentFirst(languages, 'it');

      expect(languages).toEqual([Language.En, Language.It]);
    });
  });

  describe('toRoleFormValue', () => {
    it('should map the role to the form value with a text for every language', () => {
      expect(toRoleFormValue(operators)).toEqual({
        namespace: 'USER_MANAGEMENT',
        translations: {
          en: { name: 'Operators', description: 'Daily operations' },
          it: { name: 'Operatori', description: 'Operazioni quotidiane' },
        },
        permissions: ['USER_READ'],
      });
    });

    it('should leave empty the texts of a missing language', () => {
      const untranslated = {
        ...operators,
        translations: [
          { language: Language.En, name: 'Operators', description: 'Daily operations' },
        ],
      };

      expect(toRoleFormValue(untranslated).translations).toEqual({
        en: { name: 'Operators', description: 'Daily operations' },
        it: { name: '', description: '' },
      });
    });
  });

  describe('toRoleRequest', () => {
    it('should send a translation for every language with the selected permissions', () => {
      const value: RoleFormValue = {
        namespace: 'USER_MANAGEMENT',
        translations: {
          it: { name: 'Operatori', description: 'Operazioni quotidiane' },
          en: { name: 'Operators', description: 'Daily operations' },
        },
        permissions: ['USER_READ', 'USER_DELETE'],
      };

      expect(toRoleRequest(value)).toEqual({
        translations: [
          { language: Language.En, name: 'Operators', description: 'Daily operations' },
          { language: Language.It, name: 'Operatori', description: 'Operazioni quotidiane' },
        ],
        permissions: ['USER_READ', 'USER_DELETE'],
      });
    });
  });
});
