import { TestBed } from '@angular/core/testing';
import { ActivatedRouteSnapshot, RouterStateSnapshot } from '@angular/router';
import { HasUnsavedChanges, unsavedChangesGuard } from 'app/core/routing/unsaved-changes.guard';
import { ConfirmDialogService } from 'app/core/utils/services/confirm-dialog.service';

describe('unsavedChangesGuard', () => {
  let confirmDialog: { confirmDiscardChanges: ReturnType<typeof vi.fn> };

  beforeEach(() => {
    confirmDialog = { confirmDiscardChanges: vi.fn() };
    TestBed.configureTestingModule({
      providers: [{ provide: ConfirmDialogService, useValue: confirmDialog }],
    });
  });

  function canLeave(component: Partial<HasUnsavedChanges>) {
    return TestBed.runInInjectionContext(() =>
      unsavedChangesGuard(
        component,
        {} as ActivatedRouteSnapshot,
        {} as RouterStateSnapshot,
        {} as RouterStateSnapshot,
      ),
    );
  }

  it('should leave a page that does not track changes', () => {
    expect(canLeave({})).toBe(true);
    expect(confirmDialog.confirmDiscardChanges).not.toHaveBeenCalled();
  });

  it('should leave a page without unsaved changes', () => {
    expect(canLeave({ hasUnsavedChanges: () => false })).toBe(true);
    expect(confirmDialog.confirmDiscardChanges).not.toHaveBeenCalled();
  });

  it('should leave a page with unsaved changes when the discard is confirmed', async () => {
    const result = canLeave({ hasUnsavedChanges: () => true });

    confirmDialog.confirmDiscardChanges.mock.lastCall![0]();

    expect(await result).toBe(true);
  });

  it('should stay on a page with unsaved changes when the discard is rejected', async () => {
    const result = canLeave({ hasUnsavedChanges: () => true });

    confirmDialog.confirmDiscardChanges.mock.lastCall![1]();

    expect(await result).toBe(false);
  });
});
