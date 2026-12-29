import { Component, input } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';
import { Badge } from 'primeng/badge';

@Component({
  selector: 'app-item-count',
  imports: [TranslatePipe, Badge],
  templateUrl: './item-count.component.html',
})
export class ItemCountComponent {
  readonly labelKey = input.required<string>();
  readonly count = input.required<number>();
}
