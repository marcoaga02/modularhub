import { Language, PermissionGroup, RoleResponse } from 'app/core/api/generated';
import { UUID } from 'app/core/api/models/uuid';
import {
  deleteBlockedReason,
  RoleFormValue,
  toRoleFormValue,
  toRoleRequest,
  visibleGroups,
} from 'app/core/pages/role-detail/role-detail.utils';

describe('role detail utils', () => {
  const core: PermissionGroup = {
    namespace: 'CORE',
    icon: 'pi pi-server',
    permissions: ['CORE:ROLE_MANAGEMENT'],
  };
  const userManagement: PermissionGroup = {
    namespace: 'USER_MANAGEMENT',
    icon: 'pi pi-user',
    permissions: [
      'USER_MANAGEMENT:USER_READ',
      'USER_MANAGEMENT:USER_CREATE',
      'USER_MANAGEMENT:USER_DELETE',
    ],
  };
  const catalog = [core, userManagement];

  const operators: RoleResponse = {
    id: 'operators-id' as UUID,
    namespace: 'USER_MANAGEMENT',
    admin: false,
    system: false,
    translations: [
      { language: Language.En, name: 'Operators', description: 'Daily operations' },
      { language: Language.It, name: 'Operatori', description: 'Operazioni quotidiane' },
    ],
    permissions: ['USER_MANAGEMENT:USER_READ'],
    userCount: 0,
  };

  describe('visibleGroups', () => {
    it('should show every group to the admin role', () => {
      expect(visibleGroups(catalog, { admin: true }, 'CORE')).toEqual(catalog);
    });

    it('should show only the group of the scope to a custom role', () => {
      expect(visibleGroups(catalog, { admin: false }, 'USER_MANAGEMENT')).toEqual([userManagement]);
    });

    it('should show only the group of the scope to another system role', () => {
      expect(visibleGroups(catalog, { admin: false }, 'CORE')).toEqual([core]);
    });

    it('should show only the group of the chosen scope to a new role', () => {
      expect(visibleGroups(catalog, null, 'CORE')).toEqual([core]);
    });

    it('should show no group until a scope is chosen', () => {
      expect(visibleGroups(catalog, null, '')).toEqual([]);
    });

    it('should show no group for a scope missing from the catalog', () => {
      expect(visibleGroups(catalog, { admin: false }, 'UNKNOWN')).toEqual([]);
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

  describe('toRoleFormValue', () => {
    it('should map the role to the form value with a text for every language', () => {
      expect(toRoleFormValue(operators)).toEqual({
        namespace: 'USER_MANAGEMENT',
        translations: {
          en: { name: 'Operators', description: 'Daily operations' },
          it: { name: 'Operatori', description: 'Operazioni quotidiane' },
        },
        permissions: ['USER_MANAGEMENT:USER_READ'],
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
        permissions: ['USER_MANAGEMENT:USER_READ', 'USER_MANAGEMENT:USER_DELETE'],
      };

      expect(toRoleRequest(value)).toEqual({
        translations: [
          { language: Language.En, name: 'Operators', description: 'Daily operations' },
          { language: Language.It, name: 'Operatori', description: 'Operazioni quotidiane' },
        ],
        permissions: ['USER_MANAGEMENT:USER_READ', 'USER_MANAGEMENT:USER_DELETE'],
      });
    });
  });
});
