import { Component, input, output } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';
import { Button } from 'primeng/button';

@Component({
  selector: 'app-empty-state',
  imports: [TranslatePipe, Button],
  templateUrl: './empty-state.component.html',
  host: {
    class: 'flex flex-col items-center gap-3 rounded-xl border bg-content px-6 py-12 text-center',
  },
})
export class EmptyStateComponent {
  readonly icon = input.required<string>();
  readonly heading = input.required<string>();
  readonly message = input.required<string>();
  readonly filtered = input(false);
  readonly clearFilters = output<void>();
}
