import { vi } from 'vitest';
import { ConfirmDialogService } from 'app/core/utils/services/confirm-dialog.service';

/** Mock whose dialogs never open, with the real choice between asking and leaving directly. */
export function mockConfirmDialog() {
  return {
    confirm: vi.fn(),
    confirmDiscardChanges: vi.fn(),
    confirmLeave: ConfirmDialogService.prototype.confirmLeave,
  };
}
