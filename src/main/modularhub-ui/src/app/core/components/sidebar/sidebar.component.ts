import { Component, computed, inject, linkedSignal, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { NavigationEnd, Router } from '@angular/router';
import { TranslatePipe } from '@ngx-translate/core';
import { filter, map } from 'rxjs';
import { AccountService } from 'app/core/api/services/account.service';
import { PluginService } from 'app/core/api/services/plugin.service';
import { AuthService } from 'app/core/auth/auth.service';
import {
  MenuItem,
  SidebarLinkComponent,
} from 'app/core/components/sidebar-link/sidebar-link.component';
import { authorizedCorePages } from 'app/core/routing/core-pages';
import { topLevelPath } from 'app/core/utils/functions/route.utils';

@Component({
  selector: 'app-sidebar',
  imports: [SidebarLinkComponent, TranslatePipe],
  templateUrl: './sidebar.component.html',
  host: {
    class: 'relative z-20 shrink-0 transition-[width] duration-300',
    '[class.w-64]': 'isPinned()',
    '[class.w-16]': '!isPinned()',
  },
})
export class SidebarComponent {
  private readonly authService = inject(AuthService);
  private readonly router = inject(Router);
  private readonly account = inject(AccountService).account;
  private readonly plugins = inject(PluginService).plugins;

  protected readonly isPinned = signal(true);
  protected readonly isHovered = signal(false);
  private readonly url = toSignal(
    this.router.events.pipe(
      filter((event) => event instanceof NavigationEnd),
      map((event) => event.urlAfterRedirects),
    ),
    { initialValue: this.router.url },
  );

  protected readonly isExpanded = computed(() => this.isPinned() || this.isHovered());
  protected readonly isFloating = computed(() => this.isHovered() && !this.isPinned());
  protected readonly pluginItems = computed<MenuItem[]>(() =>
    this.plugins().map((plugin) => ({
      path: plugin.path,
      icon: plugin.icon,
      label: plugin.description,
    })),
  );
  protected readonly settingsItems = computed<MenuItem[]>(() =>
    authorizedCorePages(this.account()?.permissions ?? []).map((page) => ({
      path: page.path,
      icon: page.icon,
      label: page.title,
    })),
  );
  protected readonly isSettingsActive = computed(() => {
    const path = topLevelPath(this.url());
    return this.settingsItems().some((item) => item.path === path);
  });
  protected readonly isSettingsOpen = linkedSignal(() => this.isSettingsActive());

  protected onPinToggleClick() {
    this.isPinned.update((pinned) => !pinned);
    this.isHovered.set(false);
  }

  protected onSettingsClick() {
    if (!this.isExpanded()) {
      this.isHovered.set(true);
      this.isSettingsOpen.set(true);
      return;
    }
    this.isSettingsOpen.update((open) => !open);
  }

  protected onLogoutClick() {
    this.authService.logout();
  }
}
