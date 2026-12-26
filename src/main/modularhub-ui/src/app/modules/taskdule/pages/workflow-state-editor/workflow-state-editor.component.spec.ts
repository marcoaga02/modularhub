import { ComponentFixture, TestBed } from '@angular/core/testing';
import { NgModel } from '@angular/forms';
import { By } from '@angular/platform-browser';
import { provideTranslateService } from '@ngx-translate/core';
import { Button } from 'primeng/button';
import { InputText } from 'primeng/inputtext';
import { UUID } from 'app/core/api/models/uuid';
import { WorkflowStateResponse, WorkflowTransition } from 'app/modules/taskdule/api/generated';
import {
  WorkflowStateEditorComponent,
  WorkflowStateUpdate,
} from 'app/modules/taskdule/pages/workflow-state-editor/workflow-state-editor.component';
import { WorkflowStateSwitchesComponent } from 'app/modules/taskdule/pages/workflow-state-switches/workflow-state-switches.component';
import { WorkflowStateTransitionsComponent } from 'app/modules/taskdule/pages/workflow-state-transitions/workflow-state-transitions.component';

describe('WorkflowStateEditorComponent', () => {
  const EDIT = 'pi pi-pencil';
  const CONFIRM = 'pi pi-check';
  const CANCEL = 'pi pi-times';
  const DELETE = 'pi pi-trash';
  const todo = stateWith('To do', true);
  const doing = stateWith('Doing');
  const done = stateWith('Done', false, true);
  const todoToDoing: WorkflowTransition = { from: todo.id, to: doing.id };
  const doingToDone: WorkflowTransition = { from: doing.id, to: done.id };

  function stateWith(
    name: string,
    initialState = false,
    finalState = false,
  ): WorkflowStateResponse {
    return { id: `${name}-id` as UUID, name, initialState, finalState, taskCount: 0 };
  }

  let fixture: ComponentFixture<WorkflowStateEditorComponent>;
  let updates: WorkflowStateUpdate[];
  let removed: WorkflowStateResponse[];
  let changes: WorkflowTransition[][];

  async function setUp(state: WorkflowStateResponse) {
    TestBed.configureTestingModule({ providers: [provideTranslateService()] });
    fixture = TestBed.createComponent(WorkflowStateEditorComponent);
    fixture.componentRef.setInput('state', state);
    fixture.componentRef.setInput('states', [todo, doing, done]);
    fixture.componentRef.setInput('transitions', [todoToDoing]);
    updates = [];
    removed = [];
    changes = [];
    fixture.componentInstance.update.subscribe((update) => updates.push(update));
    fixture.componentInstance.remove.subscribe((state) => removed.push(state));
    fixture.componentInstance.transitionsChange.subscribe((t) => changes.push(t));
    await fixture.whenStable();
  }

  function nameInput() {
    return fixture.debugElement.query(By.directive(InputText));
  }

  function nameModel(): NgModel {
    return nameInput().injector.get(NgModel);
  }

  async function typeName(name: string) {
    nameModel().viewToModelUpdate(name);
    await fixture.whenStable();
  }

  function button(icon: string): Button {
    return fixture.debugElement
      .queryAll(By.directive(Button))
      .map((debug) => debug.componentInstance as Button)
      .find((button) => button.icon === icon)!;
  }

  function click(icon: string) {
    button(icon).onClick.emit(new MouseEvent('click'));
  }

  function switchesPanel(): WorkflowStateSwitchesComponent {
    return fixture.debugElement.query(By.directive(WorkflowStateSwitchesComponent))
      .componentInstance;
  }

  function transitionsPanel(): WorkflowStateTransitionsComponent {
    return fixture.debugElement.query(By.directive(WorkflowStateTransitionsComponent))
      .componentInstance;
  }

  describe('rename', () => {
    beforeEach(() => setUp(doing));

    async function startRename() {
      click(EDIT);
      await fixture.whenStable();
    }

    it('should show the name field only after asking to rename', async () => {
      expect(nameInput()).toBeNull();

      await startRename();

      expect(nameModel().value).toBe('Doing');
    });

    it('should rename the state with the typed name when confirmed', async () => {
      await startRename();
      await typeName('  In progress ');

      click(CONFIRM);

      expect(updates).toEqual([
        {
          id: doing.id,
          request: { name: 'In progress', initialState: false, finalState: false },
        },
      ]);
    });

    it('should rename the state on enter', async () => {
      await startRename();
      await typeName('In progress');

      nameInput().triggerEventHandler('keydown.enter');

      expect(updates).toHaveLength(1);
    });

    it('should close the name field once the state is renamed', async () => {
      await startRename();

      fixture.componentRef.setInput('state', { ...doing, name: 'In progress' });
      await fixture.whenStable();

      expect(nameInput()).toBeNull();
    });

    it('should discard the typed name when cancelled', async () => {
      await startRename();
      await typeName('In progress');

      click(CANCEL);
      await fixture.whenStable();
      expect(nameInput()).toBeNull();

      await startRename();
      expect(nameModel().value).toBe('Doing');
      expect(updates).toEqual([]);
    });

    it('should discard the typed name on escape', async () => {
      await startRename();
      await typeName('In progress');

      nameInput().triggerEventHandler('keydown.escape');
      await fixture.whenStable();
      expect(nameInput()).toBeNull();

      await startRename();
      expect(nameModel().value).toBe('Doing');
    });

    it('should not rename the state with the name of another one', async () => {
      await startRename();
      await typeName('done');

      nameInput().triggerEventHandler('keydown.enter');

      expect(updates).toEqual([]);
      expect(button(CONFIRM).disabled).toBe(true);
    });

    it('should not rename the state with a blank name', async () => {
      await startRename();
      await typeName('  ');

      nameInput().triggerEventHandler('keydown.enter');

      expect(updates).toEqual([]);
    });

    it('should discard the rename when another state is shown', async () => {
      await startRename();
      await typeName('In progress');

      fixture.componentRef.setInput('state', done);
      await fixture.whenStable();
      expect(nameInput()).toBeNull();

      await startRename();
      expect(nameModel().value).toBe('Done');
    });
  });

  describe('flags', () => {
    it('should update the state with the changed flag', async () => {
      await setUp(doing);

      switchesPanel().flagsChange.emit({ finalState: true });

      expect(updates).toEqual([
        { id: doing.id, request: { name: 'Doing', initialState: false, finalState: true } },
      ]);
    });
  });

  describe('delete', () => {
    it('should ask to delete the state', async () => {
      await setUp(doing);

      click(DELETE);

      expect(removed).toEqual([doing]);
    });

    it('should not allow to delete the initial state', async () => {
      await setUp(todo);

      expect(button(DELETE).disabled).toBe(true);
    });
  });

  describe('transitions', () => {
    it('should pass on the changed transitions', async () => {
      await setUp(doing);

      transitionsPanel().transitionsChange.emit([todoToDoing, doingToDone]);

      expect(changes).toEqual([[todoToDoing, doingToDone]]);
    });
  });
});
