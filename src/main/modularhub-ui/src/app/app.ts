import { Location, NgClass } from '@angular/common';
import { afterNextRender, Component, inject } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { TranslatePipe } from '@ngx-translate/core';
import { ConfirmDialog } from 'primeng/confirmdialog';
import { Toast, ToastPassThroughOptions } from 'primeng/toast';
import { takePasswordUpdateStatus } from 'app/core/auth/password-update';
import { TopbarComponent } from 'app/core/components/topbar/topbar.component';
import { NotificationService } from 'app/core/utils/services/notification.service';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, TopbarComponent, ConfirmDialog, Toast, TranslatePipe, NgClass],
  templateUrl: './app.html',
  styleUrl: './app.css',
})
export class App {
  private readonly notifications = inject(NotificationService);
  private readonly location = inject(Location);

  protected readonly toastPT: ToastPassThroughOptions = {
    messageContent: {
      class: 'justify-between',
    },
  };

  private readonly passwordUpdated = takePasswordUpdateStatus(this.location) === 'success';

  constructor() {
    afterNextRender(() => {
      if (this.passwordUpdated) {
        this.notifications.success('core.auth.password-updated');
      }
    });
  }
}
