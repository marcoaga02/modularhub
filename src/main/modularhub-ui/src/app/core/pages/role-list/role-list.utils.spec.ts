import { Language, PermissionGroup, RoleResponse } from 'app/core/api/generated';
import { UUID } from 'app/core/api/models/uuid';
import { groupRolesByScope, upsertRole } from 'app/core/pages/role-list/role-list.utils';

describe('role list utils', () => {
  function role(
    id: string,
    namespace: string,
    system: boolean,
    en: string,
    it: string,
  ): RoleResponse {
    return {
      id: id as UUID,
      namespace,
      system,
      translations: [
        { language: Language.En, name: en, description: `${en} description` },
        { language: Language.It, name: it, description: `${it} description` },
      ],
      permissions: [],
      userCount: 0,
    };
  }

  const admin = role('admin', 'CORE', true, 'Administrator', 'Amministratore');
  const roleEditor = role('role-editor', 'CORE', false, 'Role editor', 'Editor ruoli');
  const userManager = role(
    'user-manager',
    'USER_MANAGEMENT',
    true,
    'User manager',
    'Gestore utenti',
  );
  const projectManager = role(
    'project-manager',
    'USER_MANAGEMENT',
    false,
    'Project manager',
    'Capo progetto',
  );
  const auditor = role('auditor', 'USER_MANAGEMENT', false, 'Auditor', 'Revisore');

  const catalog: PermissionGroup[] = [
    { namespace: 'CORE', icon: 'pi pi-server', permissions: ['ROLE_MANAGEMENT'] },
    { namespace: 'USER_MANAGEMENT', icon: 'pi pi-user', permissions: ['USER_READ'] },
  ];

  describe('groupRolesByScope', () => {
    it('should group the roles by scope in the catalog order with the scope icon', () => {
      const groups = groupRolesByScope(catalog, [projectManager, roleEditor, admin], Language.En);

      expect(groups.map((group) => [group.namespace, group.icon])).toEqual([
        ['CORE', 'pi pi-server'],
        ['USER_MANAGEMENT', 'pi pi-user'],
      ]);
      expect(groups.map((group) => group.roles.map((item) => item.id))).toEqual([
        ['admin', 'role-editor'],
        ['project-manager'],
      ]);
    });

    it('should leave out the scopes without roles', () => {
      const groups = groupRolesByScope(catalog, [projectManager], Language.En);

      expect(groups.map((group) => group.namespace)).toEqual(['USER_MANAGEMENT']);
    });

    it('should leave out the roles whose scope is not in the catalog', () => {
      const groups = groupRolesByScope(
        catalog,
        [admin, { ...projectManager, namespace: 'REMOVED' }],
        Language.En,
      );

      expect(groups.flatMap((group) => group.roles.map((item) => item.id))).toEqual(['admin']);
    });

    it('should put the system roles first and then the others, each sorted by name', () => {
      const groups = groupRolesByScope(
        catalog,
        [projectManager, auditor, userManager],
        Language.En,
      );

      expect(groups.at(0)!.roles.map((item) => item.label)).toEqual([
        'User manager',
        'Auditor',
        'Project manager',
      ]);
    });

    it('should label and sort the roles in the given language', () => {
      const groups = groupRolesByScope(
        catalog,
        [projectManager, auditor, userManager],
        Language.It,
      );

      expect(groups.at(0)!.roles.map((item) => item.label)).toEqual([
        'Gestore utenti',
        'Capo progetto',
        'Revisore',
      ]);
    });

    it('should keep every field of the role', () => {
      const groups = groupRolesByScope(catalog, [admin], Language.En);

      expect(groups.at(0)!.roles).toEqual([{ ...admin, label: 'Administrator' }]);
    });

    it('should return no groups when there are no roles', () => {
      expect(groupRolesByScope(catalog, [], Language.En)).toEqual([]);
    });
  });

  describe('upsertRole', () => {
    it('should replace the role with the same id keeping its position', () => {
      const renamed = { ...projectManager, permissions: ['USER_READ'] };

      expect(upsertRole([admin, projectManager, auditor], renamed)).toEqual([
        admin,
        renamed,
        auditor,
      ]);
    });

    it('should append the role when no role has its id', () => {
      expect(upsertRole([admin], auditor)).toEqual([admin, auditor]);
    });

    it('should not modify the given roles', () => {
      const roles = [admin];

      upsertRole(roles, auditor);

      expect(roles).toEqual([admin]);
    });
  });
});
