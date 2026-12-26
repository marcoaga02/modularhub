import { Component, computed, inject, signal, viewChild } from '@angular/core';
import { ActivatedRoute } from '@angular/router';
import { TranslatePipe } from '@ngx-translate/core';
import { Button } from 'primeng/button';
import { DialogService } from 'primeng/dynamicdialog';
import { ProgressSpinner } from 'primeng/progressspinner';
import { Tag } from 'primeng/tag';
import { finalize, Observable, retry, switchMap, tap } from 'rxjs';
import { UUID } from 'app/core/api/models/uuid';
import { AccountService } from 'app/core/api/services/account.service';
import { HasUnsavedChanges } from 'app/core/routing/unsaved-changes.guard';
import { FORM_DIALOG_CONFIG } from 'app/core/utils/constants/dialog';
import { MAX_RETRY_ATTEMPTS, RETRY_DELAY_MS } from 'app/core/utils/constants/retry';
import { ConfirmDialogService } from 'app/core/utils/services/confirm-dialog.service';
import {
  WorkflowResponse,
  WorkflowStateRequest,
  WorkflowStateResponse,
  WorkflowTransition,
} from 'app/modules/taskdule/api/generated';
import { WorkflowService } from 'app/modules/taskdule/api/services/workflow.service';
import { shownState } from 'app/modules/taskdule/pages/project-workflow/project-workflow.utils';
import { WorkflowStateCreateComponent } from 'app/modules/taskdule/pages/workflow-state-create/workflow-state-create.component';
import {
  WorkflowStateDeleteComponent,
  WorkflowStateDeleteConfig,
} from 'app/modules/taskdule/pages/workflow-state-delete/workflow-state-delete.component';
import {
  WorkflowStateEditorComponent,
  WorkflowStateUpdate,
} from 'app/modules/taskdule/pages/workflow-state-editor/workflow-state-editor.component';
import { WorkflowStateViewComponent } from 'app/modules/taskdule/pages/workflow-state-view/workflow-state-view.component';
import { WorkflowStatesComponent } from 'app/modules/taskdule/pages/workflow-states/workflow-states.component';
import { TaskdulePermissions } from 'app/modules/taskdule/utils/constants/permissions';
import { injectWriteQueue } from 'app/modules/taskdule/utils/functions/write-queue.utils';

@Component({
  selector: 'app-project-workflow',
  imports: [
    TranslatePipe,
    Button,
    ProgressSpinner,
    Tag,
    WorkflowStateCreateComponent,
    WorkflowStateEditorComponent,
    WorkflowStateViewComponent,
    WorkflowStatesComponent,
  ],
  templateUrl: './project-workflow.component.html',
  host: {
    class: 'flex flex-col gap-6',
    '(window:beforeunload)': 'onBeforeUnload($event)',
  },
})
export class ProjectWorkflowComponent implements HasUnsavedChanges {
  private readonly workflowService = inject(WorkflowService);
  private readonly accountService = inject(AccountService);
  private readonly confirmDialog = inject(ConfirmDialogService);
  private readonly dialogService = inject(DialogService);
  private readonly projectId = inject(ActivatedRoute).snapshot.paramMap.get('uuid') as UUID;
  private readonly enqueue = injectWriteQueue(() => this.fetchWorkflow());

  private readonly statesComponent = viewChild(WorkflowStatesComponent);
  private readonly createComponent = viewChild(WorkflowStateCreateComponent);

  protected readonly loading = signal(true);
  protected readonly workflow = signal<WorkflowResponse>({ states: [], transitions: [] });
  protected readonly selectedId = signal<UUID | null>(null);
  protected readonly creating = signal(false);
  protected readonly saving = signal(false);

  protected readonly canManage = computed(() =>
    this.accountService.hasPermission(TaskdulePermissions.PROJECT_WORKFLOW_MANAGE),
  );
  protected readonly shown = computed(() => shownState(this.workflow().states, this.selectedId()));
  protected readonly listSelectedId = computed(() =>
    this.creating() ? undefined : this.shown()?.id,
  );
  protected readonly draftName = computed(() => (this.creating() ? '' : null));

  constructor() {
    this.fetchWorkflow()
      .pipe(retry({ count: MAX_RETRY_ATTEMPTS, delay: RETRY_DELAY_MS }))
      .subscribe({
        next: () => this.loading.set(false),
        error: () => this.loading.set(false),
      });
  }

  hasUnsavedChanges(): boolean {
    return this.createComponent()?.hasChanges() ?? false;
  }

  protected onAddClick() {
    this.creating.set(true);
    this.statesComponent()?.scrollToEnd();
  }

  protected onSelectState(id: UUID) {
    this.confirmLeave(() => {
      this.creating.set(false);
      this.selectedId.set(id);
    });
  }

  protected onCreate(request: WorkflowStateRequest) {
    this.saving.set(true);
    this.enqueue(
      this.workflowService.createState(this.projectId, request).pipe(
        switchMap((created) =>
          this.fetchWorkflow().pipe(
            tap(() => {
              this.creating.set(false);
              this.selectedId.set(created.id);
              this.statesComponent()?.scrollToEnd();
            }),
          ),
        ),
        finalize(() => this.saving.set(false)),
      ),
    );
  }

  protected onUpdate({ id, request }: WorkflowStateUpdate) {
    this.enqueue(this.thenReload(this.workflowService.updateState(this.projectId, id, request)));
  }

  protected onRemove(state: WorkflowStateResponse) {
    if (state.taskCount === 0) {
      this.confirmDialog.confirm(
        'modules.taskdule.pages.project-workflow.delete-state.title',
        'modules.taskdule.pages.project-workflow.delete-state.message',
        () => this.deleteState(state.id),
      );
      return;
    }
    this.dialogService
      .open<WorkflowStateDeleteComponent, WorkflowStateDeleteConfig>(WorkflowStateDeleteComponent, {
        ...FORM_DIALOG_CONFIG,
        width: '32rem',
        data: { state, workflow: this.workflow() },
      })
      ?.onClose.subscribe((targetId: UUID | undefined) => {
        if (targetId) {
          this.deleteState(state.id, targetId);
        }
      });
  }

  protected onReorder(states: WorkflowStateResponse[]) {
    this.workflow.update((workflow) => ({ ...workflow, states }));
    this.enqueue(
      this.workflowService.reorderStates(
        this.projectId,
        states.map((state) => state.id),
      ),
    );
  }

  protected onTransitionsChange(transitions: WorkflowTransition[]) {
    this.workflow.update((workflow) => ({ ...workflow, transitions }));
    this.enqueue(this.workflowService.updateTransitions(this.projectId, transitions));
  }

  protected onBeforeUnload(event: BeforeUnloadEvent) {
    if (this.hasUnsavedChanges()) {
      event.preventDefault();
    }
  }

  private deleteState(stateId: UUID, targetId?: UUID) {
    this.enqueue(
      this.thenReload(this.workflowService.deleteState(this.projectId, stateId, targetId)),
    );
  }

  private thenReload(write: Observable<unknown>) {
    return write.pipe(switchMap(() => this.fetchWorkflow()));
  }

  private confirmLeave(leave: () => void) {
    if (this.hasUnsavedChanges()) {
      this.confirmDialog.confirmDiscardChanges(leave);
    } else {
      leave();
    }
  }

  private fetchWorkflow() {
    return this.workflowService
      .getWorkflow(this.projectId)
      .pipe(tap((workflow) => this.workflow.set(workflow)));
  }
}
