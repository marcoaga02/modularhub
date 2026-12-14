import { Component, input } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';
import { ProjectResponse } from 'app/modules/taskflow/api/generated';

@Component({
  selector: 'app-project-card',
  imports: [TranslatePipe],
  templateUrl: './project-card.component.html',
  host: { class: 'flex flex-col gap-3 rounded-xl border bg-content p-5' },
})
export class ProjectCardComponent {
  readonly project = input.required<ProjectResponse>();
}
