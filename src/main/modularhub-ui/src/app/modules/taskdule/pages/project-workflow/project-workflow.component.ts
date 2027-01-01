import { Component, computed, inject, signal, viewChild } from '@angular/core';
import { ActivatedRoute } from '@angular/router';
import { TranslatePipe } from '@ngx-translate/core';
import { Button } from 'primeng/button';
import { DialogService } from 'primeng/dynamicdialog';
import { Tag } from 'primeng/tag';
import { finalize, switchMap, tap } from 'rxjs';
import { UUID } from 'app/core/api/models/uuid';
import { ItemCountComponent } from 'app/core/components/item-count/item-count.component';
import { LoadErrorComponent } from 'app/core/components/load-error/load-error.component';
import { HasUnsavedChanges } from 'app/core/routing/unsaved-changes.guard';
import { FORM_DIALOG_CONFIG } from 'app/core/utils/constants/dialog';
import { ConfirmDialogService } from 'app/core/utils/services/confirm-dialog.service';
import { NotificationService } from 'app/core/utils/services/notification.service';
import {
  ProjectPermission,
  ProjectResponse,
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
import { WorkflowSkeletonComponent } from 'app/modules/taskdule/pages/workflow-skeleton/workflow-skeleton.component';
import { WorkflowStateViewComponent } from 'app/modules/taskdule/pages/workflow-state-view/workflow-state-view.component';
import { WorkflowStatesComponent } from 'app/modules/taskdule/pages/workflow-states/workflow-states.component';
import { injectWriteQueue } from 'app/modules/taskdule/utils/functions/write-queue.utils';

@Component({
  selector: 'app-project-workflow',
  imports: [
    TranslatePipe,
    Button,
    Tag,
    ItemCountComponent,
    LoadErrorComponent,
    WorkflowStateCreateComponent,
    WorkflowStateEditorComponent,
    WorkflowSkeletonComponent,
    WorkflowStateViewComponent,
    WorkflowStatesComponent,
  ],
  templateUrl: './project-workflow.component.html',
  host: {
    class: 'flex flex-col gap-6 lg:h-full',
    '(window:beforeunload)': 'onBeforeUnload($event)',
  },
})
export class ProjectWorkflowComponent implements HasUnsavedChanges {
  private readonly workflowService = inject(WorkflowService);
  private readonly confirmDialog = inject(ConfirmDialogService);
  private readonly notifications = inject(NotificationService);
  private readonly dialogService = inject(DialogService);
  private readonly project: ProjectResponse = inject(ActivatedRoute).snapshot.data['project'];
  private readonly enqueue = injectWriteQueue(() => this.fetchWorkflow());
  protected readonly canManage = this.project.permissions.includes(
    ProjectPermission.WorkflowManage,
  );

  private readonly statesComponent = viewChild(WorkflowStatesComponent);
  private readonly createComponent = viewChild(WorkflowStateCreateComponent);
  private readonly editorComponent = viewChild(WorkflowStateEditorComponent);

  protected readonly loading = signal(true);
  protected readonly loadFailed = signal(false);
  protected readonly workflow = signal<WorkflowResponse>({ states: [], transitions: [] });
  protected readonly selectedId = signal<UUID | null>(null);
  protected readonly creating = signal(false);
  protected readonly saving = signal(false);

  protected readonly shown = computed(() => shownState(this.workflow().states, this.selectedId()));
  protected readonly listSelectedId = computed(() =>
    this.creating() ? undefined : this.shown()?.id,
  );

  constructor() {
    this.loadWorkflow();
  }

  hasUnsavedChanges(): boolean {
    return (
      (this.createComponent()?.hasChanges() ?? false) ||
      (this.editorComponent()?.hasChanges() ?? false)
    );
  }

  protected loadWorkflow() {
    this.loading.set(true);
    this.loadFailed.set(false);
    this.fetchWorkflow().subscribe({
      next: () => this.loading.set(false),
      error: () => {
        this.loading.set(false);
        this.loadFailed.set(true);
      },
    });
  }

  protected onAddClick() {
    this.confirmDialog.confirmLeave(this.hasUnsavedChanges(), () => this.creating.set(true));
  }

  protected onSelectState(id: UUID) {
    this.confirmDialog.confirmLeave(this.hasUnsavedChanges(), () => {
      this.creating.set(false);
      this.selectedId.set(id);
    });
  }

  protected onCreate(request: WorkflowStateRequest) {
    this.saving.set(true);
    this.enqueue(
      this.workflowService.createState(this.project.id, request).pipe(
        tap(() =>
          this.notifications.success('modules.taskdule.pages.project-workflow.creation-message'),
        ),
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
    this.enqueue(
      this.workflowService
        .updateState(this.project.id, id, request)
        .pipe(switchMap(() => this.fetchWorkflow())),
    );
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
        this.project.id,
        states.map((state) => state.id),
      ),
    );
  }

  protected onTransitionsChange(transitions: WorkflowTransition[]) {
    this.workflow.update((workflow) => ({ ...workflow, transitions }));
    this.enqueue(this.workflowService.updateTransitions(this.project.id, transitions));
  }

  protected onBeforeUnload(event: BeforeUnloadEvent) {
    if (this.hasUnsavedChanges()) {
      event.preventDefault();
    }
  }

  private deleteState(stateId: UUID, targetId?: UUID) {
    this.enqueue(
      this.workflowService.deleteState(this.project.id, stateId, targetId).pipe(
        tap(() =>
          this.notifications.success('modules.taskdule.pages.project-workflow.delete-message'),
        ),
        switchMap(() => this.fetchWorkflow()),
      ),
    );
  }

  private fetchWorkflow() {
    return this.workflowService
      .getWorkflow(this.project.id)
      .pipe(tap((workflow) => this.workflow.set(workflow)));
  }
}
