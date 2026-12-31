import { inject, Injectable } from '@angular/core';
import { UUID } from 'app/core/api/models/uuid';
import { ConfirmDialogService } from 'app/core/utils/services/confirm-dialog.service';
import { NotificationService } from 'app/core/utils/services/notification.service';
import { UserService } from 'app/modules/user-management/api/services/user.service';

const RESET_PASSWORD = 'modules.user-management.reset-password';

@Injectable({ providedIn: 'root' })
export class PasswordResetService {
  private readonly confirmDialog = inject(ConfirmDialogService);
  private readonly userService = inject(UserService);
  private readonly notifications = inject(NotificationService);

  /** Asks for confirmation, then has the identity provider email a reset link to the user. */
  resetPassword(userId: UUID): void {
    this.confirmDialog.confirm(
      `${RESET_PASSWORD}.confirmation-title`,
      `${RESET_PASSWORD}.confirmation-message`,
      () => this.sendResetEmail(userId),
    );
  }

  private sendResetEmail(userId: UUID) {
    this.userService.resetPassword(userId).subscribe({
      next: () => this.notifications.success(`${RESET_PASSWORD}.success`),
      error: () => undefined,
    });
  }
}
