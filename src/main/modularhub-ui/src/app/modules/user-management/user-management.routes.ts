import { Routes } from '@angular/router';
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
