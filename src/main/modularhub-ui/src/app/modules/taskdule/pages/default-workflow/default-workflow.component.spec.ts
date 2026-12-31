import { ComponentFixture, TestBed } from '@angular/core/testing';
import { By } from '@angular/platform-browser';
import { provideTranslateService, TranslateService } from '@ngx-translate/core';
import { Button } from 'primeng/button';
import { of, Subject, throwError } from 'rxjs';
import { Mock } from 'vitest';
import { Language } from 'app/core/api/generated';
import { UUID } from 'app/core/api/models/uuid';
import { AccountService } from 'app/core/api/services/account.service';
import { LoadErrorComponent } from 'app/core/components/load-error/load-error.component';
import { ConfirmDialogService } from 'app/core/utils/services/confirm-dialog.service';
import { NotificationService } from 'app/core/utils/services/notification.service';
import { mockConfirmDialog } from 'app/core/utils/testing/confirm-dialog.fixtures';
import {
  DefaultWorkflowResponse,
  DefaultWorkflowStateRequest,
  DefaultWorkflowStateResponse,
  WorkflowTransition,
} from 'app/modules/taskdule/api/generated';
import { DefaultWorkflowService } from 'app/modules/taskdule/api/services/default-workflow.service';
import { DefaultWorkflowComponent } from 'app/modules/taskdule/pages/default-workflow/default-workflow.component';
import { toLocalizedStates } from 'app/modules/taskdule/pages/default-workflow/default-workflow.utils';
import { DefaultWorkflowStateCreateComponent } from 'app/modules/taskdule/pages/default-workflow-state-create/default-workflow-state-create.component';
import { DefaultWorkflowStateEditorComponent } from 'app/modules/taskdule/pages/default-workflow-state-editor/default-workflow-state-editor.component';
import { WorkflowStateViewComponent } from 'app/modules/taskdule/pages/workflow-state-view/workflow-state-view.component';
import { WorkflowStatesComponent } from 'app/modules/taskdule/pages/workflow-states/workflow-states.component';
import { TaskdulePermissions } from 'app/modules/taskdule/utils/constants/permissions';

describe('DefaultWorkflowComponent', () => {
  const NEW_STATE = 'modules.taskdule.pages.project-workflow.new-state';
  const todo = stateWith('To do', 'Da fare', true);
  const doing = stateWith('Doing', 'In corso');
  const done = stateWith('Done', 'Fatto', false, true);
  const review = stateWith('Review', 'Revisione');
  const todoToDoing: WorkflowTransition = { from: todo.id, to: doing.id };
  const workflow: DefaultWorkflowResponse = {
    states: [todo, doing, done],
    transitions: [todoToDoing],
  };
  const reloaded: DefaultWorkflowResponse = { states: [todo, done], transitions: [] };

  function stateWith(
    en: string,
    it: string,
    initialState = false,
    finalState = false,
  ): DefaultWorkflowStateResponse {
    return {
      id: `${en}-id` as UUID,
      translations: [
        { language: Language.En, name: en },
        { language: Language.It, name: it },
      ],
      initialState,
      finalState,
    };
  }

  let fixture: ComponentFixture<DefaultWorkflowComponent>;
  let granted: string[];
  let confirmDialog: ReturnType<typeof mockConfirmDialog>;
  let notifications: { success: Mock };
  let defaultWorkflowService: {
    getWorkflow: Mock;
    createState: Mock;
    updateState: Mock;
    deleteState: Mock;
    reorderStates: Mock;
    updateTransitions: Mock;
  };

  beforeEach(() => {
    granted = [TaskdulePermissions.DEFAULT_WORKFLOW_MANAGE];
    confirmDialog = mockConfirmDialog();
    notifications = { success: vi.fn() };
    confirmDialog.confirm.mockImplementation(
      (_header: string, _message: string, accept: () => void) => accept(),
    );
    defaultWorkflowService = {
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
          provide: AccountService,
          useValue: { hasPermission: (permission: string) => granted.includes(permission) },
        },
        { provide: ConfirmDialogService, useValue: confirmDialog },
        { provide: NotificationService, useValue: notifications },
        { provide: DefaultWorkflowService, useValue: defaultWorkflowService },
      ],
    });
    TestBed.inject(TranslateService).use('it');
    fixture = TestBed.createComponent(DefaultWorkflowComponent);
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

  function editorPanel(): DefaultWorkflowStateEditorComponent {
    return fixture.debugElement.query(By.directive(DefaultWorkflowStateEditorComponent))
      ?.componentInstance;
  }

  function createPanel(): DefaultWorkflowStateCreateComponent {
    return fixture.debugElement.query(By.directive(DefaultWorkflowStateCreateComponent))
      ?.componentInstance;
  }

  function viewPanel(): WorkflowStateViewComponent {
    return fixture.debugElement.query(By.directive(WorkflowStateViewComponent))?.componentInstance;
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

  async function select(state: DefaultWorkflowStateResponse) {
    statesPanel().selectState.emit(state.id);
    await fixture.whenStable();
  }

  describe('load', () => {
    it('should list the states named in the current language', async () => {
      await setUp();

      expect(statesPanel().states()).toEqual(toLocalizedStates(workflow.states, Language.It));
      expect(statesPanel().transitions()).toEqual(workflow.transitions);
    });

    it('should edit the initial state until another one is selected', async () => {
      await setUp();

      expect(statesPanel().selectedId()).toBe(todo.id);
      expect(editorPanel().state()).toBe(todo);
      expect(editorPanel().states()).toEqual(workflow.states);

      await select(doing);

      expect(statesPanel().selectedId()).toBe(doing.id);
      expect(editorPanel().state()).toBe(doing);
    });

    it('should show the workflow read only without the default workflow permission', async () => {
      granted = [TaskdulePermissions.PROJECT_READ];

      await setUp();

      expect(statesPanel().canManage()).toBe(false);
      expect(viewPanel().state().name).toBe('Da fare');
      expect(editorPanel()).toBeUndefined();
      expect(newStateButton()).toBeUndefined();
    });

    it('should load the workflow again on retry when it cannot be loaded', async () => {
      defaultWorkflowService.getWorkflow
        .mockReset()
        .mockReturnValueOnce(throwError(() => new Error('down')))
        .mockReturnValue(of(workflow));
      await setUp();

      await retry();

      expect(loadError()).toBeUndefined();
      expect(statesPanel().states()).toEqual(toLocalizedStates(workflow.states, Language.It));
    });
  });

  describe('states', () => {
    beforeEach(() => setUp());

    it('should update the state and reload the workflow', async () => {
      const request: DefaultWorkflowStateRequest = {
        translations: doing.translations,
        initialState: false,
        finalState: true,
      };

      editorPanel().update.emit({ id: doing.id, request });
      await fixture.whenStable();

      expect(defaultWorkflowService.updateState).toHaveBeenCalledWith(doing.id, request);
      expect(editorPanel().states()).toEqual(reloaded.states);
    });

    it('should delete the state once confirmed and reload the workflow', async () => {
      await select(doing);

      editorPanel().remove.emit(doing);
      await fixture.whenStable();

      expect(defaultWorkflowService.deleteState).toHaveBeenCalledWith(doing.id);
      expect(notifications.success).toHaveBeenCalledExactlyOnceWith(
        'modules.taskdule.pages.project-workflow.delete-message',
      );
      expect(editorPanel().state()).toBe(todo);
    });

    it('should show the new order right away and save it without reloading', async () => {
      statesPanel().reorder.emit(toLocalizedStates([todo, done, doing], Language.It));
      await fixture.whenStable();

      expect(editorPanel().states()).toEqual([todo, done, doing]);
      expect(defaultWorkflowService.reorderStates).toHaveBeenCalledWith([
        todo.id,
        done.id,
        doing.id,
      ]);
      expect(defaultWorkflowService.getWorkflow).toHaveBeenCalledTimes(1);
    });

    it('should show the new transitions right away and save them without reloading', async () => {
      editorPanel().transitionsChange.emit([]);
      await fixture.whenStable();

      expect(editorPanel().transitions()).toEqual([]);
      expect(defaultWorkflowService.updateTransitions).toHaveBeenCalledWith([]);
      expect(defaultWorkflowService.getWorkflow).toHaveBeenCalledTimes(1);
    });

    it('should leave the changed names for another state only once confirmed', async () => {
      vi.spyOn(editorPanel(), 'hasChanges').mockReturnValue(true);

      await select(doing);
      expect(editorPanel().state()).toBe(todo);
      confirmDialog.confirmDiscardChanges.mock.lastCall![0]();
      await fixture.whenStable();

      expect(editorPanel().state()).toBe(doing);
    });

    it('should start a creation over changed names only once confirmed', async () => {
      vi.spyOn(editorPanel(), 'hasChanges').mockReturnValue(true);

      await startCreation();
      expect(createPanel()).toBeUndefined();
      confirmDialog.confirmDiscardChanges.mock.lastCall![0]();
      await fixture.whenStable();

      expect(createPanel()).toBeDefined();
    });
  });

  describe('creation', () => {
    const request: DefaultWorkflowStateRequest = {
      translations: review.translations,
      initialState: false,
      finalState: false,
    };

    beforeEach(() => setUp());

    it('should open the creation of a state as a draft at the end of the list', async () => {
      await startCreation();

      expect(createPanel().states()).toEqual(workflow.states);
      expect(statesPanel().draftName()).toBe('');
      expect(statesPanel().selectedId()).toBeUndefined();
      expect(statesPanel().scrollToEnd).toHaveBeenCalled();
    });

    it('should create the state, reload the workflow and show the created state', async () => {
      defaultWorkflowService.getWorkflow.mockReturnValue(
        of({ ...workflow, states: [...workflow.states, review] }),
      );
      await startCreation();

      createPanel().create.emit(request);
      await fixture.whenStable();

      expect(defaultWorkflowService.createState).toHaveBeenCalledWith(request);
      expect(notifications.success).toHaveBeenCalledExactlyOnceWith(
        'modules.taskdule.pages.project-workflow.creation-message',
      );
      expect(statesPanel().draftName()).toBeNull();
      expect(editorPanel().state()).toBe(review);
    });

    it('should keep the draft when the state is not created', async () => {
      const creation = new Subject<DefaultWorkflowStateResponse>();
      defaultWorkflowService.createState.mockReturnValue(creation);
      await startCreation();

      createPanel().create.emit(request);
      await fixture.whenStable();
      expect(createPanel().saving()).toBe(true);

      creation.error(new Error('conflict'));
      await fixture.whenStable();

      expect(notifications.success).not.toHaveBeenCalled();
      expect(createPanel().saving()).toBe(false);
    });

    it('should leave a filled draft for another state only once confirmed', async () => {
      await startCreation();
      vi.spyOn(createPanel(), 'hasChanges').mockReturnValue(true);

      await select(doing);
      expect(createPanel()).toBeDefined();
      confirmDialog.confirmDiscardChanges.mock.lastCall![0]();
      await fixture.whenStable();

      expect(editorPanel().state()).toBe(doing);
    });

    it('should close the creation on cancel', async () => {
      await startCreation();

      createPanel().cancelled.emit();
      await fixture.whenStable();

      expect(statesPanel().draftName()).toBeNull();
      expect(editorPanel().state()).toBe(todo);
    });
  });

  describe('hasUnsavedChanges', () => {
    beforeEach(() => setUp());

    it('should have no unsaved changes when nothing is being edited', () => {
      expect(fixture.componentInstance.hasUnsavedChanges()).toBe(false);
    });

    it('should have unsaved changes while the names of the state are changed', () => {
      vi.spyOn(editorPanel(), 'hasChanges').mockReturnValue(true);

      expect(fixture.componentInstance.hasUnsavedChanges()).toBe(true);
    });

    it('should have unsaved changes while the draft is filled', async () => {
      await startCreation();
      vi.spyOn(createPanel(), 'hasChanges').mockReturnValue(true);

      expect(fixture.componentInstance.hasUnsavedChanges()).toBe(true);
    });
  });
});
