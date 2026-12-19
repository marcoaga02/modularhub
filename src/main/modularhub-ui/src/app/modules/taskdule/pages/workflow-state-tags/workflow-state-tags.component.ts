import { Component, input } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';
import { Tag } from 'primeng/tag';
import { WorkflowStateResponse } from 'app/modules/taskdule/api/generated';

@Component({
  selector: 'app-workflow-state-tags',
  imports: [TranslatePipe, Tag],
  templateUrl: './workflow-state-tags.component.html',
  host: { class: 'contents' },
})
export class WorkflowStateTagsComponent {
  readonly state = input.required<WorkflowStateResponse>();
}
