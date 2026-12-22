import { CORE_PAGES } from 'app/core/routing/core-pages';
import { CorePermissions } from 'app/core/utils/constants/permissions';
import { RoleListComponent } from 'app/core/pages/role-list/role-list.component';

describe('core pages', () => {
  const roles = CORE_PAGES.find((p) => p.path === 'roles')!;

  it('should protect the roles page with the role management permission', () => {
    expect(roles.permission).toBe(CorePermissions.ROLE_MANAGEMENT);
  });

  it('should lazy load the role list page', async () => {
    expect(await roles.loadComponent!()).toBe(RoleListComponent);
  });
});
