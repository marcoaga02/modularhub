import { Location, NgClass } from '@angular/common';
import { afterNextRender, Component, inject } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { TranslatePipe } from '@ngx-translate/core';
import { MessageService } from 'primeng/api';
import { ConfirmDialog } from 'primeng/confirmdialog';
import { DialogService } from 'primeng/dynamicdialog';
import { Toast, ToastPassThroughOptions } from 'primeng/toast';
import { takePasswordUpdateStatus } from 'app/core/auth/password-update';
import { SidebarComponent } from 'app/core/components/sidebar/sidebar.component';
import { TopbarComponent } from 'app/core/components/topbar/topbar.component';

@Component({
  selector: 'app-root',
  imports: [
    RouterOutlet,
    TopbarComponent,
    SidebarComponent,
    ConfirmDialog,
    Toast,
    TranslatePipe,
    NgClass,
  ],
  providers: [DialogService],
  templateUrl: './app.html',
  styleUrl: './app.css',
})
export class App {
  private readonly messageService = inject(MessageService);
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
        this.messageService.add({ severity: 'success', detail: 'core.auth.password-updated' });
      }
    });
  }
}
