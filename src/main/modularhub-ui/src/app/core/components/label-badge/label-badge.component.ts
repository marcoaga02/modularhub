import { Component, input } from '@angular/core';

@Component({
  selector: 'app-label-badge',
  templateUrl: './label-badge.component.html',
  host: { class: 'flex min-w-0 items-center gap-2' },
})
export class LabelBadgeComponent {
  readonly label = input.required<string>();
  readonly badge = input.required<string>();
}
