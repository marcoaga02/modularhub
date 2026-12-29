import { Routes } from '@angular/router';
import { AppNavItem, Breadcrumb, BREADCRUMB_KEY } from 'app/core/routing/app-nav';
import { unsavedChangesGuard } from 'app/core/routing/unsaved-changes.guard';

export const USER_MANAGEMENT_ROUTES: Routes = [
  {
    path: '',
    data: {
      [BREADCRUMB_KEY]: {
        label: 'modules.user-management.pages.user-list.title',
      } satisfies Breadcrumb,
    },
    loadComponent: () =>
      import('app/modules/user-management/pages/user-list/user-list.component').then(
        (m) => m.UserListComponent,
      ),
    canDeactivate: [unsavedChangesGuard],
  },
];

export const USER_MANAGEMENT_NAV_ITEMS: AppNavItem[] = [
  { labelKey: 'modules.user-management.pages.user-list.title', icon: 'pi pi-users', path: '' },
];
