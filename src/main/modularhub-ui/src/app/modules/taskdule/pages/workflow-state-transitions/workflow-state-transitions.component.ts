import { Component, computed, input, output } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { TranslatePipe } from '@ngx-translate/core';
import { Checkbox } from 'primeng/checkbox';
import { SectionTitleComponent } from 'app/core/components/section-title/section-title.component';
import { WorkflowStateResponse, WorkflowTransition } from 'app/modules/taskdule/api/generated';
import {
  toggleTransition,
  TRANSITION_DIRECTIONS,
  TRANSITION_ICONS,
  transitionOptions,
  TransitionOption,
} from 'app/modules/taskdule/pages/project-workflow/project-workflow.utils';
import { WorkflowStateTagsComponent } from 'app/modules/taskdule/pages/workflow-state-tags/workflow-state-tags.component';

@Component({
  selector: 'app-workflow-state-transitions',
  imports: [
    FormsModule,
    TranslatePipe,
    Checkbox,
    SectionTitleComponent,
    WorkflowStateTagsComponent,
  ],
  templateUrl: './workflow-state-transitions.component.html',
  host: { class: '@container flex flex-col gap-4 px-6 py-4' },
})
export class WorkflowStateTransitionsComponent {
  readonly state = input.required<WorkflowStateResponse>();
  readonly states = input.required<WorkflowStateResponse[]>();
  readonly transitions = input.required<WorkflowTransition[]>();
  readonly transitionsChange = output<WorkflowTransition[]>();

  protected readonly groups = computed(() =>
    TRANSITION_DIRECTIONS.map((direction) => ({
      direction,
      icon: TRANSITION_ICONS[direction],
      options: transitionOptions(this.states(), this.transitions(), this.state().id, direction),
    })),
  );

  protected onOptionChange(option: TransitionOption) {
    this.transitionsChange.emit(toggleTransition(this.transitions(), option.transition));
  }
}
