import { Component, input } from '@angular/core';
import { RouterLink, RouterLinkActive } from '@angular/router';
import { TranslatePipe } from '@ngx-translate/core';

export interface MenuItem {
  path: string;
  icon?: string;
  label: string;
}

@Component({
  selector: 'app-sidebar-link',
  imports: [RouterLink, RouterLinkActive, TranslatePipe],
  templateUrl: './sidebar-link.component.html',
  host: { class: 'block' },
})
export class SidebarLinkComponent {
  readonly item = input.required<MenuItem>();
  readonly expanded = input(true);
}
