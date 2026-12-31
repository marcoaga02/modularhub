import { Component, output } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';
import { Button } from 'primeng/button';
import { EmptyStateComponent } from 'app/core/components/empty-state/empty-state.component';

@Component({
  selector: 'app-load-error',
  imports: [TranslatePipe, Button, EmptyStateComponent],
  templateUrl: './load-error.component.html',
  host: { class: 'block' },
})
export class LoadErrorComponent {
  readonly retry = output<void>();
}
