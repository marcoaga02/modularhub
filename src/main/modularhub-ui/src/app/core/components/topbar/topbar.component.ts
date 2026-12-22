import { Component, computed, inject } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';
import { Avatar, AvatarPassThroughOptions } from 'primeng/avatar';
import { DialogService } from 'primeng/dynamicdialog';
import { Popover, PopoverPassThroughOptions } from 'primeng/popover';
import { Toolbar } from 'primeng/toolbar';
import { AccountService } from 'app/core/api/services/account.service';
import { AuthService } from 'app/core/auth/auth.service';
import { AccountDetailComponent } from 'app/core/pages/account-detail/account-detail.component';
import { FORM_DIALOG_CONFIG } from 'app/core/utils/constants/dialog';
import { getFullName, getInitials } from 'app/core/utils/functions/person-name.utils';

@Component({
  selector: 'app-topbar',
  imports: [TranslatePipe, Avatar, Popover, Toolbar],
  templateUrl: './topbar.component.html',
})
export class TopbarComponent {
  private readonly accountService = inject(AccountService);
  private readonly authService = inject(AuthService);
  private readonly dialogService = inject(DialogService);

  protected readonly avatarPT: AvatarPassThroughOptions = {
    root: { class: 'cursor-pointer' },
  };
  protected readonly popoverPT: PopoverPassThroughOptions = {
    root: { class: 'rounded-xl before:hidden after:hidden' },
    content: { class: 'p-0' },
  };

  protected readonly account = this.accountService.account;

  protected readonly initials = computed(() => {
    const account = this.account();
    return account ? getInitials(account.firstName, account.lastName) : '';
  });
  protected readonly fullName = computed(() => {
    const account = this.account();
    return account ? getFullName(account.firstName, account.lastName) : '';
  });

  protected onProfileClick() {
    this.dialogService.open(AccountDetailComponent, {
      ...FORM_DIALOG_CONFIG,
      width: '32rem',
      closeOnEscape: true,
      dismissableMask: true,
    });
  }

  protected onLogoutClick() {
    this.authService.logout();
  }
}
