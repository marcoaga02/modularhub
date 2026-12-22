import { Route } from '@angular/router';
import { AppInfo, AppNavItem } from 'app/core/routing/app-nav';
import { CorePermissions } from 'app/core/utils/constants/permissions';

export interface CorePage extends AppNavItem {
  permission: string;
  loadComponent: Route['loadComponent'];
}

export const SETTINGS_PATH = 'settings';

export const SETTINGS_APP: AppInfo = {
  name: 'core.routing.settings',
  icon: 'pi pi-cog',
};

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
