import { Component, computed, inject, signal, viewChild } from '@angular/core';
import { RouterLink } from '@angular/router';
import { TranslatePipe } from '@ngx-translate/core';
import { Button } from 'primeng/button';
import { Message } from 'primeng/message';
import { ProgressSpinner } from 'primeng/progressspinner';
import { Tag } from 'primeng/tag';
import { finalize, Observable, retry, switchMap, tap } from 'rxjs';
import { UUID } from 'app/core/api/models/uuid';
import { AccountService } from 'app/core/api/services/account.service';
import { HasUnsavedChanges } from 'app/core/routing/unsaved-changes.guard';
import { MAX_RETRY_ATTEMPTS, RETRY_DELAY_MS } from 'app/core/utils/constants/retry';
import { injectCurrentLang } from 'app/core/utils/functions/language.utils';
import { ConfirmDialogService } from 'app/core/utils/services/confirm-dialog.service';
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
import { WorkflowStateViewComponent } from 'app/modules/taskdule/pages/workflow-state-view/workflow-state-view.component';
import { WorkflowStatesComponent } from 'app/modules/taskdule/pages/workflow-states/workflow-states.component';
import { PROJECT_LIST_URL } from 'app/modules/taskdule/taskdule.routes';
import { TaskdulePermissions } from 'app/modules/taskdule/utils/constants/permissions';
import { injectWriteQueue } from 'app/modules/taskdule/utils/functions/write-queue.utils';

@Component({
  selector: 'app-default-workflow',
  imports: [
    RouterLink,
    TranslatePipe,
    Button,
    Message,
    ProgressSpinner,
    Tag,
    DefaultWorkflowStateCreateComponent,
    DefaultWorkflowStateEditorComponent,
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
  private readonly currentLang = injectCurrentLang();
  private readonly enqueue = injectWriteQueue(() => this.fetchWorkflow());

  private readonly statesComponent = viewChild(WorkflowStatesComponent);
  private readonly createComponent = viewChild(DefaultWorkflowStateCreateComponent);
  private readonly editorComponent = viewChild(DefaultWorkflowStateEditorComponent);

  protected readonly projectListUrl = PROJECT_LIST_URL;
  protected readonly loading = signal(true);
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
    this.fetchWorkflow()
      .pipe(retry({ count: MAX_RETRY_ATTEMPTS, delay: RETRY_DELAY_MS }))
      .subscribe({
        next: () => this.loading.set(false),
        error: () => this.loading.set(false),
      });
  }

  hasUnsavedChanges(): boolean {
    return (
      (this.createComponent()?.hasChanges() ?? false) ||
      (this.editorComponent()?.hasChanges() ?? false)
    );
  }

  protected onAddClick() {
    this.confirmLeave(() => {
      this.creating.set(true);
      this.statesComponent()?.scrollToEnd();
    });
  }

  protected onSelectState(id: UUID) {
    this.confirmLeave(() => {
      this.creating.set(false);
      this.selectedId.set(id);
    });
  }

  protected onCreate(request: DefaultWorkflowStateRequest) {
    this.saving.set(true);
    this.enqueue(
      this.defaultWorkflowService.createState(request).pipe(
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
    this.enqueue(this.thenReload(this.defaultWorkflowService.updateState(id, request)));
  }

  protected onRemove(state: DefaultWorkflowStateResponse) {
    this.confirmDialog.confirm(
      'modules.taskdule.pages.project-workflow.delete-state.title',
      'modules.taskdule.pages.project-workflow.delete-state.message',
      () => this.enqueue(this.thenReload(this.defaultWorkflowService.deleteState(state.id))),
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
    return this.defaultWorkflowService
      .getWorkflow()
      .pipe(tap((workflow) => this.workflow.set(workflow)));
  }
}
