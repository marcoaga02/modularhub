import { PermissionGroup } from 'app/core/api/generated';
import {
  summarizeSelection,
  toggleGroup,
} from 'app/core/components/role-permissions/role-permissions.utils';

describe('role permissions utils', () => {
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
});
