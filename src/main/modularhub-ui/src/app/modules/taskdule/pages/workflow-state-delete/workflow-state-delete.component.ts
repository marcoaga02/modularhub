import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { TranslatePipe } from '@ngx-translate/core';
import { Button } from 'primeng/button';
import { DynamicDialogConfig, DynamicDialogRef } from 'primeng/dynamicdialog';
import { Select } from 'primeng/select';
import { Tooltip } from 'primeng/tooltip';
import { UUID } from 'app/core/api/models/uuid';
import { WorkflowResponse, WorkflowStateResponse } from 'app/modules/taskdule/api/generated';
import {
  targetStates,
  transitionCount,
} from 'app/modules/taskdule/pages/workflow-state-delete/workflow-state-delete.utils';

export interface WorkflowStateDeleteConfig {
  state: WorkflowStateResponse;
  workflow: WorkflowResponse;
}

@Component({
  selector: 'app-workflow-state-delete',
  imports: [FormsModule, TranslatePipe, Button, Select, Tooltip],
  templateUrl: './workflow-state-delete.component.html',
  host: { class: 'flex min-h-0 flex-1 flex-col' },
})
export class WorkflowStateDeleteComponent {
  private readonly config =
    inject<DynamicDialogConfig<WorkflowStateDeleteConfig>>(DynamicDialogConfig);
  private readonly ref = inject(DynamicDialogRef);

  protected readonly state = this.config.data!.state;
  protected readonly targets = targetStates(this.config.data!.workflow.states, this.state.id);
  protected readonly transitionCount = transitionCount(
    this.config.data!.workflow.transitions,
    this.state.id,
  );

  protected readonly targetId = signal<UUID | null>(null);

  protected onCancelClick() {
    this.ref.close();
  }

  protected onDeleteClick() {
    this.ref.close(this.targetId());
  }
}
