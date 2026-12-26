import { NgComponentOutlet } from '@angular/common';
import { Component, computed, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { NavigationEnd, Router, RouterLink } from '@angular/router';
import { TranslatePipe } from '@ngx-translate/core';
import { Avatar, AvatarPassThroughOptions } from 'primeng/avatar';
import { DialogService } from 'primeng/dynamicdialog';
import { Popover, PopoverPassThroughOptions } from 'primeng/popover';
import { Toolbar } from 'primeng/toolbar';
import { filter, map } from 'rxjs';
import { AccountService } from 'app/core/api/services/account.service';
import { PluginService } from 'app/core/api/services/plugin.service';
import { AuthService } from 'app/core/auth/auth.service';
import { findCurrentApp } from 'app/core/components/topbar/topbar.utils';
import { AccountDetailComponent } from 'app/core/pages/account-detail/account-detail.component';
import { ShellContextService } from 'app/core/routing/shell-context.service';
import { FORM_DIALOG_CONFIG } from 'app/core/utils/constants/dialog';
import { registeredPlugins } from 'app/core/utils/functions/nav.utils';
import { getFullName, getInitials } from 'app/core/utils/functions/person-name.utils';
import { topLevelPath } from 'app/core/utils/functions/route.utils';
import { PLUGIN_REGISTRY } from 'app/plugin-registry';

@Component({
  selector: 'app-topbar',
  imports: [NgComponentOutlet, RouterLink, TranslatePipe, Avatar, Popover, Toolbar],
  templateUrl: './topbar.component.html',
})
export class TopbarComponent {
  private readonly accountService = inject(AccountService);
  private readonly authService = inject(AuthService);
  private readonly dialogService = inject(DialogService);
  private readonly pluginService = inject(PluginService);
  private readonly router = inject(Router);
  private readonly shellContext = inject(ShellContextService).context;

  protected readonly avatarPT: AvatarPassThroughOptions = {
    root: { class: 'cursor-pointer' },
  };
  protected readonly popoverPT: PopoverPassThroughOptions = {
    root: { class: 'rounded-xl before:hidden after:hidden' },
    content: { class: 'p-0' },
  };

  protected readonly account = this.accountService.account;
  private readonly url = toSignal(
    this.router.events.pipe(
      filter((event) => event instanceof NavigationEnd),
      map((event) => event.urlAfterRedirects),
    ),
    { initialValue: this.router.url },
  );

  protected readonly apps = computed(() =>
    registeredPlugins(this.pluginService.plugins(), PLUGIN_REGISTRY),
  );
  protected readonly currentPath = computed(() => topLevelPath(this.url()));
  protected readonly currentApp = computed(() => findCurrentApp(this.currentPath(), this.apps()));
  protected readonly contextTopbar = computed(() => {
    const context = this.shellContext();
    return context?.topbar ? { component: context.topbar, inputs: { data: context.data } } : null;
  });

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
