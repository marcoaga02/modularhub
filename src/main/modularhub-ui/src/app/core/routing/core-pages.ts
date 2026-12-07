import { Route } from '@angular/router';
import { CorePermissions } from 'app/core/utils/constants/permissions';

export interface CorePage {
  path: string;
  title: string;
  icon: string;
  permission: string;
  loadComponent: Route['loadComponent'];
}

export const CORE_PAGES: CorePage[] = [
  {
    path: 'roles',
    title: 'core.pages.role-list.title',
    icon: 'pi pi-shield',
    permission: CorePermissions.ROLE_MANAGEMENT,
    loadComponent: () =>
      import('app/core/pages/role-list/role-list.component').then((m) => m.RoleListComponent),
  },
];

export function authorizedCorePages(
  permissions: readonly string[],
  pages: CorePage[] = CORE_PAGES,
): CorePage[] {
  return pages.filter((page) => permissions.includes(page.permission));
}
