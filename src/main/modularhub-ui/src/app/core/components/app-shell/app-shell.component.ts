import { Component, inject } from '@angular/core';
import { ActivatedRoute, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { TranslatePipe } from '@ngx-translate/core';
import { ShellApp } from 'app/core/routing/app-nav';

@Component({
  selector: 'app-app-shell',
  imports: [RouterLink, RouterLinkActive, RouterOutlet, TranslatePipe],
  templateUrl: './app-shell.component.html',
  host: { class: 'flex min-h-0 flex-1' },
})
export class AppShellComponent {
  protected readonly app: ShellApp = inject(ActivatedRoute).snapshot.data['app'];
}
