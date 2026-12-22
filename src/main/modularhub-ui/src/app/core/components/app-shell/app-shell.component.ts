import { Component, computed, inject, signal } from '@angular/core';
import { ActivatedRoute, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { TranslatePipe } from '@ngx-translate/core';
import { SidebarStateService } from 'app/core/components/app-shell/sidebar-state.service';
import { ShellApp } from 'app/core/routing/app-nav';

@Component({
  selector: 'app-app-shell',
  imports: [RouterLink, RouterLinkActive, RouterOutlet, TranslatePipe],
  templateUrl: './app-shell.component.html',
  host: { class: 'flex min-h-0 flex-1' },
})
export class AppShellComponent {
  protected readonly app: ShellApp = inject(ActivatedRoute).snapshot.data['app'];
  protected readonly isPinned = inject(SidebarStateService).isPinned;

  protected readonly isHovered = signal(false);

  protected readonly isExpanded = computed(() => this.isPinned() || this.isHovered());
  protected readonly isFloating = computed(() => this.isHovered() && !this.isPinned());

  protected onPinToggleClick() {
    this.isPinned.update((pinned) => !pinned);
    this.isHovered.set(false);
  }
}
