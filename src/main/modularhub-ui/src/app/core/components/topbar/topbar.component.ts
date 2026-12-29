import { NgTemplateOutlet } from '@angular/common';
import { Component, computed, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { NavigationEnd, Router, RouterLink } from '@angular/router';
import { TranslatePipe } from '@ngx-translate/core';
import { Avatar, AvatarPassThroughOptions } from 'primeng/avatar';
import { DialogService } from 'primeng/dynamicdialog';
import { Popover, PopoverPassThroughOptions } from 'primeng/popover';
import { Toolbar, ToolbarPassThroughOptions } from 'primeng/toolbar';
import { filter, map } from 'rxjs';
import { AccountService } from 'app/core/api/services/account.service';
import { PluginService } from 'app/core/api/services/plugin.service';
import { AuthService } from 'app/core/auth/auth.service';
import { LabelBadgeComponent } from 'app/core/components/label-badge/label-badge.component';
import { findCurrentApp } from 'app/core/components/topbar/topbar.utils';
import { AccountDetailComponent } from 'app/core/pages/account-detail/account-detail.component';
import { FORM_DIALOG_CONFIG } from 'app/core/utils/constants/dialog';
import { registeredPlugins } from 'app/core/utils/functions/nav.utils';
import { getFullName, getInitials } from 'app/core/utils/functions/person-name.utils';
import { findBreadcrumbs, topLevelPath } from 'app/core/utils/functions/route.utils';
import { PLUGIN_REGISTRY } from 'app/plugin-registry';

@Component({
  selector: 'app-topbar',
  imports: [
    NgTemplateOutlet,
    RouterLink,
    TranslatePipe,
    Avatar,
    Popover,
    Toolbar,
    LabelBadgeComponent,
  ],
  templateUrl: './topbar.component.html',
})
export class TopbarComponent {
  private readonly accountService = inject(AccountService);
  private readonly authService = inject(AuthService);
  private readonly dialogService = inject(DialogService);
  private readonly pluginService = inject(PluginService);
  private readonly router = inject(Router);

  protected readonly toolbarPT: ToolbarPassThroughOptions = {
    start: { class: 'min-w-0' },
  };
  protected readonly avatarPT: AvatarPassThroughOptions = {
    root: { class: 'cursor-pointer' },
  };
  protected readonly popoverPT: PopoverPassThroughOptions = {
    root: { class: 'rounded-xl before:hidden after:hidden' },
    content: { class: 'p-0' },
  };

  protected readonly account = this.accountService.account;
  private readonly navigationEnd$ = this.router.events.pipe(
    filter((event) => event instanceof NavigationEnd),
  );
  private readonly url = toSignal(
    this.navigationEnd$.pipe(map((event) => event.urlAfterRedirects)),
    { initialValue: this.router.url },
  );
  protected readonly breadcrumbs = toSignal(
    this.navigationEnd$.pipe(map(() => findBreadcrumbs(this.router.routerState.root))),
    { initialValue: findBreadcrumbs(this.router.routerState.root) },
  );

  protected readonly apps = computed(() =>
    registeredPlugins(this.pluginService.plugins(), PLUGIN_REGISTRY),
  );
  protected readonly currentPath = computed(() => topLevelPath(this.url()));
  protected readonly currentApp = computed(() => findCurrentApp(this.currentPath(), this.apps()));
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
