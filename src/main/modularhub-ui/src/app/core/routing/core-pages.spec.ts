import { authorizedCorePages, CORE_PAGES, CorePage } from 'app/core/routing/core-pages';
import { CorePermissions } from 'app/core/utils/constants/permissions';
import { RoleListComponent } from 'app/core/pages/role-list/role-list.component';

describe('core pages', () => {
  const roles: CorePage = {
    path: 'roles',
    title: 'roles.title',
    icon: 'pi pi-shield',
    permission: 'ROLES',
    loadComponent: undefined,
  };
  const settings: CorePage = {
    path: 'settings',
    title: 'settings.title',
    icon: 'pi pi-cog',
    permission: 'SETTINGS',
    loadComponent: undefined,
  };

  describe('authorizedCorePages', () => {
    it('should keep only the pages whose permission the user has, in the declared order', () => {
      expect(authorizedCorePages(['SETTINGS', 'ROLES'], [roles, settings])).toEqual([
        roles,
        settings,
      ]);
      expect(authorizedCorePages(['SETTINGS', 'OTHER'], [roles, settings])).toEqual([settings]);
    });

    it('should return no pages when the user has no permissions', () => {
      expect(authorizedCorePages([], [roles, settings])).toEqual([]);
    });

    it('should protect the roles page with the role management permission', () => {
      expect(authorizedCorePages([CorePermissions.ROLE_MANAGEMENT]).map((p) => p.path)).toEqual([
        'roles',
      ]);
    });

    it('should lazy load the role list page', async () => {
      const page = CORE_PAGES.find((p) => p.path === 'roles')!;

      expect(await page.loadComponent!()).toBe(RoleListComponent);
    });
  });
});
