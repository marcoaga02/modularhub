import { ComponentFixture, TestBed } from '@angular/core/testing';
import { By } from '@angular/platform-browser';
import { ActivatedRoute, convertToParamMap, provideRouter } from '@angular/router';
import { provideTranslateService } from '@ngx-translate/core';
import { Button } from 'primeng/button';
import { ProgressSpinner } from 'primeng/progressspinner';
import { of, Subject, throwError } from 'rxjs';
import { Mock } from 'vitest';
import { UUID } from 'app/core/api/models/uuid';
import { AccountService } from 'app/core/api/services/account.service';
import { ConfirmDialogService } from 'app/core/utils/services/confirm-dialog.service';
import {
  WorkflowResponse,
  WorkflowStateResponse,
  WorkflowTransition,
} from 'app/modules/taskdule/api/generated';
import { WorkflowService } from 'app/modules/taskdule/api/services/workflow.service';
import { ProjectWorkflowComponent } from 'app/modules/taskdule/pages/project-workflow/project-workflow.component';
import { WorkflowStateCreateComponent } from 'app/modules/taskdule/pages/workflow-state-create/workflow-state-create.component';
import { WorkflowStateEditorComponent } from 'app/modules/taskdule/pages/workflow-state-editor/workflow-state-editor.component';
import { WorkflowStateViewComponent } from 'app/modules/taskdule/pages/workflow-state-view/workflow-state-view.component';
import { WorkflowStatesComponent } from 'app/modules/taskdule/pages/workflow-states/workflow-states.component';
import { TaskdulePermissions } from 'app/modules/taskdule/utils/constants/permissions';

describe('ProjectWorkflowComponent', () => {
  const NEW_STATE = 'modules.taskdule.pages.project-workflow.new-state';
  const projectId = 'project-id' as UUID;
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
  ): WorkflowStateResponse {
    return { id: `${name}-id` as UUID, name, initialState, finalState };
  }

  let fixture: ComponentFixture<ProjectWorkflowComponent>;
  let granted: string[];
  let confirmAccepted: boolean;
  let confirmDialog: { confirm: Mock; confirmDiscardChanges: Mock };
  let workflowService: {
    getWorkflow: Mock;
    createState: Mock;
    updateState: Mock;
    deleteState: Mock;
    reorderStates: Mock;
    updateTransitions: Mock;
  };

  beforeEach(() => {
    granted = [TaskdulePermissions.PROJECT_WORKFLOW_MANAGE];
    confirmAccepted = true;
    confirmDialog = {
      confirm: vi.fn((_header: string, _message: string, accept: () => void) => {
        if (confirmAccepted) {
          accept();
        }
      }),
      confirmDiscardChanges: vi.fn(),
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
        provideRouter([]),
        {
          provide: ActivatedRoute,
          useValue: { snapshot: { paramMap: convertToParamMap({ uuid: projectId }) } },
        },
        {
          provide: AccountService,
          useValue: { hasPermission: (permission: string) => granted.includes(permission) },
        },
        { provide: ConfirmDialogService, useValue: confirmDialog },
        { provide: WorkflowService, useValue: workflowService },
      ],
    });
    fixture = TestBed.createComponent(ProjectWorkflowComponent);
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

  async function startCreation(name = '') {
    vi.spyOn(statesPanel(), 'scrollToEnd').mockImplementation(() => {});
    newStateButton()!.onClick.emit(new MouseEvent('click'));
    await fixture.whenStable();
    createPanel().name.set(name);
    await fixture.whenStable();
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

    it('should allow to manage the workflow with the workflow permission', async () => {
      await setUp();

      expect(statesPanel().canManage()).toBe(true);
      expect(editorPanel().state()).toBe(todo);
      expect(fixture.debugElement.query(By.directive(WorkflowStateViewComponent))).toBeNull();
    });

    it('should show the workflow read only without the workflow permission', async () => {
      granted = [TaskdulePermissions.PROJECT_READ];

      await setUp();

      expect(statesPanel().canManage()).toBe(false);
      expect(viewPanel().state()).toBe(todo);
      expect(viewPanel().states()).toEqual(workflow.states);
      expect(viewPanel().transitions()).toEqual(workflow.transitions);
      expect(fixture.debugElement.query(By.directive(WorkflowStateEditorComponent))).toBeNull();
      expect(newStateButton()).toBeUndefined();
    });

    it('should stop loading when the workflow cannot be loaded', async () => {
      vi.useFakeTimers();
      workflowService.getWorkflow.mockReset().mockReturnValue(throwError(() => new Error('down')));

      const loaded = setUp();
      await vi.runAllTimersAsync();
      await loaded;
      vi.useRealTimers();

      expect(fixture.debugElement.query(By.directive(ProgressSpinner))).toBeNull();
    });

    it('should show the selected state in both panels', async () => {
      await setUp();

      await select(doing);

      expect(statesPanel().selectedId()).toBe(doing.id);
      expect(editorPanel().state()).toBe(doing);
    });

    it('should show the state chosen from the transitions of the shown one', async () => {
      granted = [TaskdulePermissions.PROJECT_READ];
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

      expect(workflowService.deleteState).toHaveBeenCalledWith(projectId, doing.id);
      expect(statesPanel().states()).toEqual(reloaded.states);
      expect(editorPanel().state()).toBe(todo);
    });

    it('should not delete the state when the deletion is not confirmed', async () => {
      confirmAccepted = false;

      editorPanel().remove.emit(doing);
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

    it('should open the creation of a state as a draft at the end of the list', async () => {
      await startCreation('Review');

      expect(createPanel().states()).toEqual(workflow.states);
      expect(statesPanel().draftName()).toBe('Review');
      expect(statesPanel().selectedId()).toBeUndefined();
      expect(statesPanel().scrollToEnd).toHaveBeenCalled();
    });

    it('should create the state, reload the workflow and show the created state', async () => {
      const withReview = { ...workflow, states: [...workflow.states, review] };
      workflowService.getWorkflow.mockReturnValue(of(withReview));
      await startCreation('Review');

      createPanel().create.emit(request);
      await fixture.whenStable();

      expect(workflowService.createState).toHaveBeenCalledWith(projectId, request);
      expect(statesPanel().states()).toEqual(withReview.states);
      expect(statesPanel().draftName()).toBeNull();
      expect(editorPanel().state()).toBe(review);
    });

    it('should show the creation in progress until the state is created', async () => {
      const creation = new Subject<WorkflowStateResponse>();
      workflowService.createState.mockReturnValue(creation);
      await startCreation('Review');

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
      await startCreation('Review');

      createPanel().create.emit(request);
      await fixture.whenStable();

      expect(createPanel().name()).toBe('Review');
      expect(createPanel().saving()).toBe(false);
      expect(statesPanel().states()).toEqual(reloaded.states);
    });

    it('should close the creation and show the shown state again on cancel', async () => {
      await startCreation();

      createPanel().cancelled.emit();
      await fixture.whenStable();

      expect(statesPanel().draftName()).toBeNull();
      expect(editorPanel().state()).toBe(todo);
    });

    it('should leave an empty draft for another state without asking', async () => {
      await startCreation();

      await select(doing);

      expect(confirmDialog.confirmDiscardChanges).not.toHaveBeenCalled();
      expect(editorPanel().state()).toBe(doing);
    });

    it('should leave a filled draft for another state only once confirmed', async () => {
      await startCreation('Review');

      await select(doing);
      expect(createPanel().name()).toBe('Review');
      confirmDialog.confirmDiscardChanges.mock.lastCall![0]();
      await fixture.whenStable();

      expect(statesPanel().draftName()).toBeNull();
      expect(editorPanel().state()).toBe(doing);
    });

    it('should have unsaved changes only while the draft is filled', async () => {
      expect(fixture.componentInstance.hasUnsavedChanges()).toBe(false);

      await startCreation();
      expect(fixture.componentInstance.hasUnsavedChanges()).toBe(false);

      createPanel().name.set('Review');
      await fixture.whenStable();
      expect(fixture.componentInstance.hasUnsavedChanges()).toBe(true);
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

    it('should send a change only after the previous one is saved', async () => {
      const firstSave = new Subject<null>();
      const secondSave = new Subject<null>();
      workflowService.updateTransitions
        .mockReturnValueOnce(firstSave)
        .mockReturnValueOnce(secondSave);

      editorPanel().transitionsChange.emit([todoToDoing, doingToDone]);
      editorPanel().transitionsChange.emit([doingToDone]);
      expect(secondSave.observed).toBe(false);

      firstSave.next(null);
      firstSave.complete();

      expect(secondSave.observed).toBe(true);
    });

    it('should still send the pending changes after leaving the page', () => {
      const firstSave = new Subject<null>();
      const secondSave = new Subject<null>();
      workflowService.updateTransitions
        .mockReturnValueOnce(firstSave)
        .mockReturnValueOnce(secondSave);
      editorPanel().transitionsChange.emit([todoToDoing, doingToDone]);
      editorPanel().transitionsChange.emit([doingToDone]);

      fixture.destroy();
      expect(firstSave.observed).toBe(true);
      firstSave.next(null);
      firstSave.complete();

      expect(secondSave.observed).toBe(true);
    });

    it('should reload the workflow after the pending changes when a change is not saved', async () => {
      const firstSave = new Subject<null>();
      const secondSave = new Subject<null>();
      const reload = new Subject<WorkflowResponse>();
      workflowService.updateTransitions
        .mockReturnValueOnce(firstSave)
        .mockReturnValueOnce(secondSave);
      workflowService.getWorkflow.mockReturnValue(reload);
      editorPanel().transitionsChange.emit([]);
      editorPanel().transitionsChange.emit([doingToDone]);

      firstSave.error(new Error('bad request'));
      expect(reload.observed).toBe(false);

      secondSave.next(null);
      secondSave.complete();
      reload.next(reloaded);
      await fixture.whenStable();

      expect(editorPanel().transitions()).toEqual(reloaded.transitions);
    });
  });
});
