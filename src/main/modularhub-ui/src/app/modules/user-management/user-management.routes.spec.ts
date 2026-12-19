import { unsavedChangesGuard } from 'app/core/routing/unsaved-changes.guard';
import { UserListComponent } from 'app/modules/user-management/pages/user-list/user-list.component';
import { USER_MANAGEMENT_ROUTES } from 'app/modules/user-management/user-management.routes';

describe('user management routes', () => {
  it('should lazy load the user list as the module page, protected from unsaved changes', async () => {
    const [list] = USER_MANAGEMENT_ROUTES;

    expect(list.path).toBe('');
    expect(list.canDeactivate).toEqual([unsavedChangesGuard]);
    expect(await list.loadComponent!()).toBe(UserListComponent);
  });
});
