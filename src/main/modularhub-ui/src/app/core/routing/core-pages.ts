import { Route } from '@angular/router';
import { AppNavItem } from 'app/core/routing/app-nav';
import { CorePermissions } from 'app/core/utils/constants/permissions';

export interface CorePage extends AppNavItem {
  permission: string;
  loadComponent: Route['loadComponent'];
}

export const SETTINGS_PATH = 'settings';

export const CORE_PAGES: CorePage[] = [
  {
    path: 'roles',
    labelKey: 'core.pages.role-list.title',
    icon: 'pi pi-shield',
    permission: CorePermissions.ROLE_MANAGEMENT,
    loadComponent: () =>
      import('app/core/pages/role-list/role-list.component').then((m) => m.RoleListComponent),
  },
];
