import { ComponentFixture, TestBed } from '@angular/core/testing';
import { By } from '@angular/platform-browser';
import { ActivatedRoute } from '@angular/router';
import { provideTranslateService } from '@ngx-translate/core';
import { Button } from 'primeng/button';
import { DialogService } from 'primeng/dynamicdialog';
import { Observable, of, Subject, throwError } from 'rxjs';
import { Mock } from 'vitest';
import { UUID } from 'app/core/api/models/uuid';
import { LoadErrorComponent } from 'app/core/components/load-error/load-error.component';
import { ConfirmDialogService } from 'app/core/utils/services/confirm-dialog.service';
import { NotificationService } from 'app/core/utils/services/notification.service';
import { mockConfirmDialog } from 'app/core/utils/testing/confirm-dialog.fixtures';
import {
  ProjectPermission,
  WorkflowResponse,
  WorkflowStateResponse,
  WorkflowTransition,
} from 'app/modules/taskdule/api/generated';
import { WorkflowService } from 'app/modules/taskdule/api/services/workflow.service';
import { ProjectWorkflowComponent } from 'app/modules/taskdule/pages/project-workflow/project-workflow.component';
import { WorkflowStateCreateComponent } from 'app/modules/taskdule/pages/workflow-state-create/workflow-state-create.component';
import {
  WorkflowStateDeleteComponent,
  WorkflowStateDeleteConfig,
} from 'app/modules/taskdule/pages/workflow-state-delete/workflow-state-delete.component';
import { WorkflowStateEditorComponent } from 'app/modules/taskdule/pages/workflow-state-editor/workflow-state-editor.component';
import { WorkflowStateViewComponent } from 'app/modules/taskdule/pages/workflow-state-view/workflow-state-view.component';
import { WorkflowStatesComponent } from 'app/modules/taskdule/pages/workflow-states/workflow-states.component';
import { MEMBER_PERMISSIONS } from 'app/modules/taskdule/utils/testing/project-role.fixtures';

describe('ProjectWorkflowComponent', () => {
  const NEW_STATE = 'modules.taskdule.pages.project-workflow.new-state';
  const projectId = 'project-id' as UUID;
  const project = { id: projectId, name: 'Website', code: 'WEB' };
  const todo = stateWith('To do', true);
  const doing = stateWith('Doing');
  const done = stateWith('Done', false, true);
  const review = stateWith('Review');
  const todoToDoing: WorkflowTransition = { from: todo.id, to: doing.id };
  const doingToDone: WorkflowTransition = { from: doing.id, to: done.id };
  const workflow: WorkflowResponse = { states: [todo, doing, done], transitions: [todoToDoing] };
  const reloaded: WorkflowResponse = { states: [todo, done], transitions: [] };

  function stateWith(
    name: string,
    initialState = false,
    finalState = false,
    taskCount = 0,
  ): WorkflowStateResponse {
    return { id: `${name}-id` as UUID, name, initialState, finalState, taskCount };
  }

  let fixture: ComponentFixture<ProjectWorkflowComponent>;
  let permissions: ProjectPermission[];
  let confirmAccepted: boolean;
  let confirmDialog: ReturnType<typeof mockConfirmDialog>;
  let notifications: { success: Mock };
  let dialogService: {
    open: Mock<
      (
        component: unknown,
        config: { data: WorkflowStateDeleteConfig },
      ) => { onClose: Observable<UUID | undefined> }
    >;
  };
  let deleteDialogClose: Subject<UUID | undefined>;
  let workflowService: {
    getWorkflow: Mock;
    createState: Mock;
    updateState: Mock;
    deleteState: Mock;
    reorderStates: Mock;
    updateTransitions: Mock;
  };

  beforeEach(() => {
    permissions = [ProjectPermission.WorkflowManage];
    confirmAccepted = true;
    confirmDialog = mockConfirmDialog();
    notifications = { success: vi.fn() };
    confirmDialog.confirm.mockImplementation(
      (_header: string, _message: string, accept: () => void) => {
        if (confirmAccepted) {
          accept();
        }
      },
    );
    dialogService = {
      open: vi.fn(() => {
        deleteDialogClose = new Subject();
        return { onClose: deleteDialogClose.asObservable() };
      }),
    };
    workflowService = {
      getWorkflow: vi.fn().mockReturnValueOnce(of(workflow)).mockReturnValue(of(reloaded)),
      createState: vi.fn().mockReturnValue(of(review)),
      updateState: vi.fn().mockReturnValue(of(doing)),
      deleteState: vi.fn().mockReturnValue(of(null)),
      reorderStates: vi.fn().mockReturnValue(of(null)),
      updateTransitions: vi.fn().mockReturnValue(of(null)),
    };
  });

  async function setUp() {
    TestBed.configureTestingModule({
      providers: [
        provideTranslateService(),
        {
          provide: ActivatedRoute,
          useValue: { snapshot: { data: { project: { ...project, permissions } } } },
        },
        { provide: ConfirmDialogService, useValue: confirmDialog },
        { provide: NotificationService, useValue: notifications },
        { provide: DialogService, useValue: dialogService },
        { provide: WorkflowService, useValue: workflowService },
      ],
    });
    fixture = TestBed.createComponent(ProjectWorkflowComponent);
    await fixture.whenStable();
  }

  function loadError(): LoadErrorComponent | undefined {
    return fixture.debugElement.query(By.directive(LoadErrorComponent))?.componentInstance;
  }

  async function retry() {
    loadError()!.retry.emit();
    await fixture.whenStable();
  }

  function statesPanel(): WorkflowStatesComponent {
    return fixture.debugElement.query(By.directive(WorkflowStatesComponent)).componentInstance;
  }

  function editorPanel(): WorkflowStateEditorComponent {
    return fixture.debugElement.query(By.directive(WorkflowStateEditorComponent)).componentInstance;
  }

  function createPanel(): WorkflowStateCreateComponent {
    return fixture.debugElement.query(By.directive(WorkflowStateCreateComponent))
      ?.componentInstance;
  }

  function newStateButton(): Button | undefined {
    return fixture.debugElement
      .queryAll(By.directive(Button))
      .map((button) => button.componentInstance)
      .find((button: Button) => button.label === NEW_STATE);
  }

  async function startCreation() {
    vi.spyOn(statesPanel(), 'scrollToEnd').mockImplementation(() => {});
    newStateButton()!.onClick.emit(new MouseEvent('click'));
    await fixture.whenStable();
  }

  function fillDraft() {
    vi.spyOn(createPanel(), 'hasChanges').mockReturnValue(true);
  }

  function viewPanel(): WorkflowStateViewComponent {
    return fixture.debugElement.query(By.directive(WorkflowStateViewComponent)).componentInstance;
  }

  async function select(state: WorkflowStateResponse) {
    statesPanel().selectState.emit(state.id);
    await fixture.whenStable();
  }

  describe('load', () => {
    it('should show the workflow of the project in both panels', async () => {
      await setUp();

      expect(workflowService.getWorkflow).toHaveBeenCalledWith(projectId);
      expect(statesPanel().states()).toEqual(workflow.states);
      expect(statesPanel().transitions()).toEqual(workflow.transitions);
      expect(editorPanel().states()).toEqual(workflow.states);
      expect(editorPanel().transitions()).toEqual(workflow.transitions);
    });

    it('should show the initial state until another one is selected', async () => {
      await setUp();

      expect(statesPanel().selectedId()).toBe(todo.id);
      expect(editorPanel().state()).toBe(todo);
    });

    it('should allow to manage the workflow with its permission', async () => {
      await setUp();

      expect(statesPanel().canManage()).toBe(true);
      expect(editorPanel().state()).toBe(todo);
      expect(fixture.debugElement.query(By.directive(WorkflowStateViewComponent))).toBeNull();
    });

    it('should show the workflow read only without its permission', async () => {
      permissions = MEMBER_PERMISSIONS;

      await setUp();

      expect(statesPanel().canManage()).toBe(false);
      expect(viewPanel().state()).toBe(todo);
      expect(viewPanel().states()).toEqual(workflow.states);
      expect(viewPanel().transitions()).toEqual(workflow.transitions);
      expect(fixture.debugElement.query(By.directive(WorkflowStateEditorComponent))).toBeNull();
      expect(newStateButton()).toBeUndefined();
    });

    it('should load the workflow again on retry when it cannot be loaded', async () => {
      workflowService.getWorkflow
        .mockReset()
        .mockReturnValueOnce(throwError(() => new Error('down')))
        .mockReturnValue(of(workflow));
      await setUp();

      await retry();

      expect(loadError()).toBeUndefined();
      expect(statesPanel().states()).toEqual(workflow.states);
    });

    it('should show the selected state in both panels', async () => {
      await setUp();

      await select(doing);

      expect(statesPanel().selectedId()).toBe(doing.id);
      expect(editorPanel().state()).toBe(doing);
    });

    it('should show the state chosen from the transitions of the shown one', async () => {
      permissions = MEMBER_PERMISSIONS;
      await setUp();

      viewPanel().selectState.emit(doing.id);
      await fixture.whenStable();

      expect(statesPanel().selectedId()).toBe(doing.id);
      expect(viewPanel().state()).toBe(doing);
    });
  });

  describe('states', () => {
    beforeEach(() => setUp());

    it('should update the state and reload the workflow', async () => {
      const request = { name: 'In progress', initialState: false, finalState: false };

      editorPanel().update.emit({ id: doing.id, request });
      await fixture.whenStable();

      expect(workflowService.updateState).toHaveBeenCalledWith(projectId, doing.id, request);
      expect(statesPanel().states()).toEqual(reloaded.states);
    });

    it('should delete the state once confirmed, reload the workflow and show the initial state', async () => {
      await select(doing);

      editorPanel().remove.emit(doing);
      await fixture.whenStable();

      expect(workflowService.deleteState).toHaveBeenCalledWith(projectId, doing.id, undefined);
      expect(notifications.success).toHaveBeenCalledExactlyOnceWith(
        'modules.taskdule.pages.project-workflow.delete-message',
      );
      expect(statesPanel().states()).toEqual(reloaded.states);
      expect(editorPanel().state()).toBe(todo);
      expect(dialogService.open).not.toHaveBeenCalled();
    });

    it('should not delete the state when the deletion is not confirmed', async () => {
      confirmAccepted = false;

      editorPanel().remove.emit(doing);
      await fixture.whenStable();

      expect(workflowService.deleteState).not.toHaveBeenCalled();
    });

    it('should ask where to move the tasks of the state before deleting it', async () => {
      const busy = stateWith('Busy', false, false, 2);

      editorPanel().remove.emit(busy);
      await fixture.whenStable();

      expect(confirmDialog.confirm).not.toHaveBeenCalled();
      expect(dialogService.open.mock.lastCall![0]).toBe(WorkflowStateDeleteComponent);
      expect(dialogService.open.mock.lastCall![1].data).toEqual({ state: busy, workflow });
      expect(workflowService.deleteState).not.toHaveBeenCalled();
    });

    it('should delete the state moving its tasks to the chosen state and reload the workflow', async () => {
      const busy = stateWith('Busy', false, false, 2);
      editorPanel().remove.emit(busy);

      deleteDialogClose.next(done.id);
      await fixture.whenStable();

      expect(workflowService.deleteState).toHaveBeenCalledWith(projectId, busy.id, done.id);
      expect(notifications.success).toHaveBeenCalledExactlyOnceWith(
        'modules.taskdule.pages.project-workflow.delete-message',
      );
      expect(statesPanel().states()).toEqual(reloaded.states);
    });

    it('should not delete the state with tasks when no target state is chosen', async () => {
      editorPanel().remove.emit(stateWith('Busy', false, false, 2));

      deleteDialogClose.next(undefined);
      await fixture.whenStable();

      expect(workflowService.deleteState).not.toHaveBeenCalled();
    });

    it('should show the new order right away and save it without reloading', async () => {
      const reordered = [todo, done, doing];

      statesPanel().reorder.emit(reordered);
      await fixture.whenStable();

      expect(statesPanel().states()).toEqual(reordered);
      expect(workflowService.reorderStates).toHaveBeenCalledWith(projectId, [
        todo.id,
        done.id,
        doing.id,
      ]);
      expect(workflowService.getWorkflow).toHaveBeenCalledTimes(1);
    });
  });

  describe('creation', () => {
    const request = { name: 'Review', initialState: false, finalState: true };

    beforeEach(() => setUp());

    it('should open the creation of a state without a selected one', async () => {
      await startCreation();

      expect(createPanel().states()).toEqual(workflow.states);
      expect(statesPanel().selectedId()).toBeUndefined();
    });

    it('should create the state, reload the workflow and show the created state', async () => {
      const withReview = { ...workflow, states: [...workflow.states, review] };
      workflowService.getWorkflow.mockReturnValue(of(withReview));
      await startCreation();

      createPanel().create.emit(request);
      await fixture.whenStable();

      expect(workflowService.createState).toHaveBeenCalledWith(projectId, request);
      expect(notifications.success).toHaveBeenCalledExactlyOnceWith(
        'modules.taskdule.pages.project-workflow.creation-message',
      );
      expect(statesPanel().states()).toEqual(withReview.states);
      expect(createPanel()).toBeUndefined();
      expect(statesPanel().scrollToEnd).toHaveBeenCalled();
      expect(editorPanel().state()).toBe(review);
    });

    it('should show the creation in progress until the state is created', async () => {
      const creation = new Subject<WorkflowStateResponse>();
      workflowService.createState.mockReturnValue(creation);
      await startCreation();

      createPanel().create.emit(request);
      await fixture.whenStable();
      expect(createPanel().saving()).toBe(true);

      creation.next(review);
      creation.complete();
      await fixture.whenStable();

      expect(createPanel()).toBeUndefined();
    });

    it('should keep the draft and show the stored workflow when the state is not created', async () => {
      workflowService.createState.mockReturnValue(throwError(() => new Error('conflict')));
      await startCreation();

      createPanel().create.emit(request);
      await fixture.whenStable();

      expect(notifications.success).not.toHaveBeenCalled();
      expect(createPanel().saving()).toBe(false);
      expect(statesPanel().states()).toEqual(reloaded.states);
    });

    it('should close the creation and show the shown state again on cancel', async () => {
      await startCreation();

      createPanel().cancelled.emit();
      await fixture.whenStable();

      expect(createPanel()).toBeUndefined();
      expect(editorPanel().state()).toBe(todo);
    });

    it('should leave an empty draft for another state without asking', async () => {
      await startCreation();

      await select(doing);

      expect(confirmDialog.confirmDiscardChanges).not.toHaveBeenCalled();
      expect(editorPanel().state()).toBe(doing);
    });

    it('should leave a filled draft for another state only once confirmed', async () => {
      await startCreation();
      fillDraft();

      await select(doing);
      expect(createPanel()).toBeDefined();
      confirmDialog.confirmDiscardChanges.mock.lastCall![0]();
      await fixture.whenStable();

      expect(createPanel()).toBeUndefined();
      expect(editorPanel().state()).toBe(doing);
    });

    it('should have unsaved changes only while the draft is filled', async () => {
      expect(fixture.componentInstance.hasUnsavedChanges()).toBe(false);

      await startCreation();
      expect(fixture.componentInstance.hasUnsavedChanges()).toBe(false);

      fillDraft();
      expect(fixture.componentInstance.hasUnsavedChanges()).toBe(true);
    });
  });

  describe('unsaved name', () => {
    beforeEach(async () => {
      await setUp();
      vi.spyOn(editorPanel(), 'hasChanges').mockReturnValue(true);
    });

    it('should have unsaved changes while the name of the state is changed', () => {
      expect(fixture.componentInstance.hasUnsavedChanges()).toBe(true);
    });

    it('should show another state only once the changes are discarded', async () => {
      await select(doing);
      expect(editorPanel().state()).toBe(todo);

      confirmDialog.confirmDiscardChanges.mock.lastCall![0]();
      await fixture.whenStable();

      expect(editorPanel().state()).toBe(doing);
    });

    it('should open the creation only once the changes are discarded', async () => {
      await startCreation();
      expect(createPanel()).toBeUndefined();

      confirmDialog.confirmDiscardChanges.mock.lastCall![0]();
      await fixture.whenStable();

      expect(createPanel()).toBeDefined();
    });
  });

  describe('transitions', () => {
    beforeEach(() => setUp());

    it('should show the new transitions right away and save them without reloading', async () => {
      const transitions = [todoToDoing, doingToDone];

      editorPanel().transitionsChange.emit(transitions);
      await fixture.whenStable();

      expect(editorPanel().transitions()).toEqual(transitions);
      expect(workflowService.updateTransitions).toHaveBeenCalledWith(projectId, transitions);
      expect(workflowService.getWorkflow).toHaveBeenCalledTimes(1);
    });
  });
});
