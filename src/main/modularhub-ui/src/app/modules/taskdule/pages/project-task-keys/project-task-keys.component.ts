import { Component, input } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';

@Component({
  selector: 'app-project-task-keys',
  imports: [TranslatePipe],
  templateUrl: './project-task-keys.component.html',
  host: { class: 'flex flex-wrap items-center gap-1.5 text-sm text-muted' },
})
export class ProjectTaskKeysComponent {
  readonly code = input.required<string>();
}
