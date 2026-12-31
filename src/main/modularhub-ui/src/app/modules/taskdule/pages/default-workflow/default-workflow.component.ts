import { Component, computed, inject, signal, viewChild } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';
import { Button } from 'primeng/button';
import { Message } from 'primeng/message';
import { Tag } from 'primeng/tag';
import { finalize, switchMap, tap } from 'rxjs';
import { UUID } from 'app/core/api/models/uuid';
import { AccountService } from 'app/core/api/services/account.service';
import { ItemCountComponent } from 'app/core/components/item-count/item-count.component';
import { LoadErrorComponent } from 'app/core/components/load-error/load-error.component';
import { HasUnsavedChanges } from 'app/core/routing/unsaved-changes.guard';
import { injectCurrentLang } from 'app/core/utils/functions/language.utils';
import { ConfirmDialogService } from 'app/core/utils/services/confirm-dialog.service';
import { NotificationService } from 'app/core/utils/services/notification.service';
import {
  DefaultWorkflowResponse,
  DefaultWorkflowStateRequest,
  DefaultWorkflowStateResponse,
  WorkflowStateResponse,
  WorkflowTransition,
} from 'app/modules/taskdule/api/generated';
import { DefaultWorkflowService } from 'app/modules/taskdule/api/services/default-workflow.service';
import {
  orderedLike,
  toLocalizedStates,
} from 'app/modules/taskdule/pages/default-workflow/default-workflow.utils';
import { DefaultWorkflowStateCreateComponent } from 'app/modules/taskdule/pages/default-workflow-state-create/default-workflow-state-create.component';
import {
  DefaultWorkflowStateEditorComponent,
  DefaultWorkflowStateUpdate,
} from 'app/modules/taskdule/pages/default-workflow-state-editor/default-workflow-state-editor.component';
import { shownState } from 'app/modules/taskdule/pages/project-workflow/project-workflow.utils';
import { WorkflowSkeletonComponent } from 'app/modules/taskdule/pages/workflow-skeleton/workflow-skeleton.component';
import { WorkflowStateViewComponent } from 'app/modules/taskdule/pages/workflow-state-view/workflow-state-view.component';
import { WorkflowStatesComponent } from 'app/modules/taskdule/pages/workflow-states/workflow-states.component';
import { TaskdulePermissions } from 'app/modules/taskdule/utils/constants/permissions';
import { injectWriteQueue } from 'app/modules/taskdule/utils/functions/write-queue.utils';

@Component({
  selector: 'app-default-workflow',
  imports: [
    TranslatePipe,
    Button,
    Message,
    Tag,
    DefaultWorkflowStateCreateComponent,
    DefaultWorkflowStateEditorComponent,
    ItemCountComponent,
    LoadErrorComponent,
    WorkflowSkeletonComponent,
    WorkflowStateViewComponent,
    WorkflowStatesComponent,
  ],
  templateUrl: './default-workflow.component.html',
  host: {
    class: 'flex flex-col gap-6',
    '(window:beforeunload)': 'onBeforeUnload($event)',
  },
})
export class DefaultWorkflowComponent implements HasUnsavedChanges {
  private readonly defaultWorkflowService = inject(DefaultWorkflowService);
  private readonly accountService = inject(AccountService);
  private readonly confirmDialog = inject(ConfirmDialogService);
  private readonly notifications = inject(NotificationService);
  private readonly currentLang = injectCurrentLang();
  private readonly enqueue = injectWriteQueue(() => this.fetchWorkflow());

  private readonly statesComponent = viewChild(WorkflowStatesComponent);
  private readonly createComponent = viewChild(DefaultWorkflowStateCreateComponent);
  private readonly editorComponent = viewChild(DefaultWorkflowStateEditorComponent);

  protected readonly loading = signal(true);
  protected readonly loadFailed = signal(false);
  protected readonly workflow = signal<DefaultWorkflowResponse>({ states: [], transitions: [] });
  protected readonly selectedId = signal<UUID | null>(null);
  protected readonly creating = signal(false);
  protected readonly saving = signal(false);

  protected readonly canManage = computed(() =>
    this.accountService.hasPermission(TaskdulePermissions.DEFAULT_WORKFLOW_MANAGE),
  );
  protected readonly localizedStates = computed(() =>
    toLocalizedStates(this.workflow().states, this.currentLang()),
  );
  protected readonly shown = computed(() => shownState(this.workflow().states, this.selectedId()));
  protected readonly localizedShown = computed(() =>
    shownState(this.localizedStates(), this.selectedId()),
  );
  protected readonly listSelectedId = computed(() =>
    this.creating() ? undefined : this.shown()?.id,
  );
  protected readonly draftName = computed(() => (this.creating() ? '' : null));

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
    this.confirmDialog.confirmLeave(this.hasUnsavedChanges(), () => {
      this.creating.set(true);
      this.statesComponent()?.scrollToEnd();
    });
  }

  protected onSelectState(id: UUID) {
    this.confirmDialog.confirmLeave(this.hasUnsavedChanges(), () => {
      this.creating.set(false);
      this.selectedId.set(id);
    });
  }

  protected onCreate(request: DefaultWorkflowStateRequest) {
    this.saving.set(true);
    this.enqueue(
      this.defaultWorkflowService.createState(request).pipe(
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

  protected onUpdate({ id, request }: DefaultWorkflowStateUpdate) {
    this.enqueue(
      this.defaultWorkflowService
        .updateState(id, request)
        .pipe(switchMap(() => this.fetchWorkflow())),
    );
  }

  protected onRemove(state: DefaultWorkflowStateResponse) {
    this.confirmDialog.confirm(
      'modules.taskdule.pages.project-workflow.delete-state.title',
      'modules.taskdule.pages.project-workflow.delete-state.message',
      () => this.deleteState(state.id),
    );
  }

  protected onReorder(states: WorkflowStateResponse[]) {
    this.workflow.update((workflow) => ({
      ...workflow,
      states: orderedLike(workflow.states, states),
    }));
    this.enqueue(this.defaultWorkflowService.reorderStates(states.map((state) => state.id)));
  }

  protected onTransitionsChange(transitions: WorkflowTransition[]) {
    this.workflow.update((workflow) => ({ ...workflow, transitions }));
    this.enqueue(this.defaultWorkflowService.updateTransitions(transitions));
  }

  protected onBeforeUnload(event: BeforeUnloadEvent) {
    if (this.hasUnsavedChanges()) {
      event.preventDefault();
    }
  }

  private deleteState(stateId: UUID) {
    this.enqueue(
      this.defaultWorkflowService.deleteState(stateId).pipe(
        tap(() =>
          this.notifications.success('modules.taskdule.pages.project-workflow.delete-message'),
        ),
        switchMap(() => this.fetchWorkflow()),
      ),
    );
  }

  private fetchWorkflow() {
    return this.defaultWorkflowService
      .getWorkflow()
      .pipe(tap((workflow) => this.workflow.set(workflow)));
  }
}
