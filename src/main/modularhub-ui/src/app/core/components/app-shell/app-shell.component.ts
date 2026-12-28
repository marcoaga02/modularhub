import { Component, computed, inject, signal } from '@angular/core';
import { ActivatedRoute, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { TranslatePipe } from '@ngx-translate/core';
import { SidebarStateService } from 'app/core/components/app-shell/sidebar-state.service';
import { AppNavItem, ShellApp } from 'app/core/routing/app-nav';
import { ShellContextService } from 'app/core/routing/shell-context.service';

const ALL_APPS: AppNavItem = {
  labelKey: 'core.components.app-shell.all-apps',
  icon: 'pi pi-th-large',
  path: '/',
};

@Component({
  selector: 'app-app-shell',
  imports: [RouterLink, RouterLinkActive, RouterOutlet, TranslatePipe],
  templateUrl: './app-shell.component.html',
  host: { class: 'flex min-h-0 flex-1' },
})
export class AppShellComponent {
  protected readonly app: ShellApp = inject(ActivatedRoute).snapshot.data['app'];
  protected readonly isPinned = inject(SidebarStateService).isPinned;
  private readonly shellContext = inject(ShellContextService).context;

  protected readonly isHovered = signal(false);

  protected readonly isExpanded = computed(() => this.isPinned() || this.isHovered());
  protected readonly isFloating = computed(() => this.isHovered() && !this.isPinned());
  protected readonly navRoute = computed(() => this.shellContext()?.route);
  protected readonly navItems = computed(() => this.shellContext()?.navItems ?? this.app.navItems);
  protected readonly back = computed(() => this.shellContext()?.back ?? ALL_APPS);

  protected onPinToggleClick() {
    this.isPinned.update((pinned) => !pinned);
    this.isHovered.set(false);
  }

  protected onNavItemClick(item: AppNavItem) {
    if (item.children && !this.isExpanded()) {
      this.isPinned.set(true);
    }
  }
}
