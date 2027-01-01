import { Component, input } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';
import { TransitionDirection } from 'app/modules/taskdule/pages/project-workflow/project-workflow.utils';

@Component({
  selector: 'app-transition-direction-badge',
  imports: [TranslatePipe],
  templateUrl: './transition-direction-badge.component.html',
  host: {
    class: 'shrink-0 rounded-md bg-accent-subtle px-2 py-0.5 text-xs font-semibold text-accent',
  },
})
export class TransitionDirectionBadgeComponent {
  readonly direction = input.required<TransitionDirection>();
}
