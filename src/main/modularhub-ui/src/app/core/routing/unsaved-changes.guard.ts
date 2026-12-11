import { inject } from '@angular/core';
import { CanDeactivateFn } from '@angular/router';
import { ConfirmDialogService } from 'app/core/utils/services/confirm-dialog.service';

export interface HasUnsavedChanges {
  hasUnsavedChanges(): boolean;
}

export const unsavedChangesGuard: CanDeactivateFn<Partial<HasUnsavedChanges>> = (component) => {
  if (!component.hasUnsavedChanges?.()) {
    return true;
  }

  const confirmDialog = inject(ConfirmDialogService);
  return new Promise<boolean>((resolve) =>
    confirmDialog.confirmDiscardChanges(
      () => resolve(true),
      () => resolve(false),
    ),
  );
};
