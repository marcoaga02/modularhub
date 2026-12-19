import { Component, computed, input } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';
import { Message } from 'primeng/message';
import { WorkflowStateResponse, WorkflowTransition } from 'app/modules/taskdule/api/generated';
import { stateTransitions } from 'app/modules/taskdule/pages/project-workflow/project-workflow.utils';

@Component({
  selector: 'app-workflow-state-warnings',
  imports: [TranslatePipe, Message],
  templateUrl: './workflow-state-warnings.component.html',
  host: { class: 'contents' },
})
export class WorkflowStateWarningsComponent {
  readonly state = input.required<WorkflowStateResponse>();
  readonly transitions = input.required<WorkflowTransition[]>();

  protected readonly summary = computed(() => stateTransitions(this.state(), this.transitions()));
}
