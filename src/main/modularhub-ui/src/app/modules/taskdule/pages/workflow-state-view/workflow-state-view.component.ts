import { Component, computed, input, output } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';
import { Badge } from 'primeng/badge';
import { UUID } from 'app/core/api/models/uuid';
import { WorkflowStateResponse, WorkflowTransition } from 'app/modules/taskdule/api/generated';
import { TRANSITION_DIRECTIONS } from 'app/modules/taskdule/pages/project-workflow/project-workflow.utils';
import { TransitionDirectionBadgeComponent } from 'app/modules/taskdule/pages/transition-direction-badge/transition-direction-badge.component';
import { WorkflowStateTagsComponent } from 'app/modules/taskdule/pages/workflow-state-tags/workflow-state-tags.component';
import { connectedStates } from 'app/modules/taskdule/pages/workflow-state-view/workflow-state-view.utils';
import { WorkflowStateWarningsComponent } from 'app/modules/taskdule/pages/workflow-state-warnings/workflow-state-warnings.component';

@Component({
  selector: 'app-workflow-state-view',
  imports: [
    TranslatePipe,
    Badge,
    TransitionDirectionBadgeComponent,
    WorkflowStateTagsComponent,
    WorkflowStateWarningsComponent,
  ],
  templateUrl: './workflow-state-view.component.html',
  host: {
    class: 'flex max-h-[40rem] flex-col lg:max-h-none overflow-hidden rounded-xl border bg-content',
  },
})
export class WorkflowStateViewComponent {
  readonly state = input.required<WorkflowStateResponse>();
  readonly states = input.required<WorkflowStateResponse[]>();
  readonly transitions = input.required<WorkflowTransition[]>();
  readonly selectState = output<UUID>();

  protected readonly connections = computed(() =>
    TRANSITION_DIRECTIONS.map((direction) => ({
      direction,
      states: connectedStates(this.states(), this.transitions(), this.state().id, direction),
    })),
  );
}
