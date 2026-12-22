import { Routes } from '@angular/router';
import { AppNavItem } from 'app/core/routing/app-nav';
import { unsavedChangesGuard } from 'app/core/routing/unsaved-changes.guard';

export const USER_MANAGEMENT_ROUTES: Routes = [
  {
    path: '',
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
