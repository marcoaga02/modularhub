import { Language, RoleSummary } from 'app/core/api/generated';
import { UUID } from 'app/core/api/models/uuid';
import {
  countAssigned,
  countChanges,
  groupAssignableRoles,
} from 'app/modules/user-management/pages/user-roles-form/user-roles-form.utils';

describe('user roles form utils', () => {
  function role(id: string, namespace: string, system: boolean, en: string, it: string) {
    return {
      id: id as UUID,
      namespace,
      admin: false,
      system,
      translations: [
        { language: Language.En, name: en, description: `${en} description` },
        { language: Language.It, name: it, description: `${it} description` },
      ],
    } satisfies RoleSummary;
  }

  const admin = role('admin', 'CORE', true, 'Administrator', 'Amministratore');
  const roleEditor = role('role-editor', 'CORE', false, 'Role editor', 'Editor ruoli');
  const auditor = role('auditor', 'CORE', false, 'Auditor', 'Revisore');
  const userManager = role('user-manager', 'USER_MANAGEMENT', true, 'User manager', 'Gestore');

  describe('groupAssignableRoles', () => {
    it('should group the roles by scope in order of first appearance', () => {
      const groups = groupAssignableRoles([userManager, admin, roleEditor], Language.En);

      expect(groups.map((group) => group.namespace)).toEqual(['USER_MANAGEMENT', 'CORE']);
    });

    it('should put the system roles first and then the others by name', () => {
      const [core] = groupAssignableRoles([roleEditor, auditor, admin], Language.En);

      expect(core.roles.map((item) => item.id)).toEqual(['admin', 'auditor', 'role-editor']);
    });

    it('should sort and describe the roles in the given language', () => {
      const [core] = groupAssignableRoles([roleEditor, auditor], Language.It);

      expect(core.roles.map((item) => [item.label, item.description])).toEqual([
        ['Editor ruoli', 'Editor ruoli description'],
        ['Revisore', 'Revisore description'],
      ]);
    });

    it('should return no groups without roles', () => {
      expect(groupAssignableRoles([], Language.En)).toEqual([]);
    });
  });

  describe('countChanges', () => {
    const a = 'a' as UUID;
    const b = 'b' as UUID;
    const c = 'c' as UUID;

    it('should be zero when the roles are the same in another order', () => {
      expect(countChanges([a, b], [b, a])).toBe(0);
    });

    it('should count the added roles', () => {
      expect(countChanges([a], [a, b, c])).toBe(2);
    });

    it('should count the removed roles', () => {
      expect(countChanges([a, b], [])).toBe(2);
    });

    it('should count both the added and the removed roles', () => {
      expect(countChanges([a, b], [b, c])).toBe(2);
    });
  });

  describe('countAssigned', () => {
    it('should count only the selected roles of the group', () => {
      const [core] = groupAssignableRoles([admin, roleEditor, auditor], Language.En);

      expect(countAssigned(core, [admin.id, userManager.id])).toBe(1);
    });
  });
});
