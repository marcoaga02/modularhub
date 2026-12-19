import { ComponentFixture, TestBed } from '@angular/core/testing';
import { NgModel } from '@angular/forms';
import { By } from '@angular/platform-browser';
import { provideTranslateService } from '@ngx-translate/core';
import { Button } from 'primeng/button';
import { Checkbox } from 'primeng/checkbox';
import { InputText } from 'primeng/inputtext';
import { SelectButton } from 'primeng/selectbutton';
import { ToggleSwitch } from 'primeng/toggleswitch';
import { UUID } from 'app/core/api/models/uuid';
import { WorkflowStateResponse, WorkflowTransition } from 'app/modules/taskdule/api/generated';
import {
  WorkflowStateEditorComponent,
  WorkflowStateUpdate,
} from 'app/modules/taskdule/pages/workflow-state-editor/workflow-state-editor.component';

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
    return { id: `${name}-id` as UUID, name, initialState, finalState };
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

  function switches(): NgModel[] {
    return fixture.debugElement
      .queryAll(By.directive(ToggleSwitch))
      .map((debug) => debug.injector.get(NgModel));
  }

  function checkboxes(): NgModel[] {
    return fixture.debugElement
      .queryAll(By.directive(Checkbox))
      .map((debug) => debug.injector.get(NgModel));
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
    it('should make the state initial', async () => {
      await setUp(doing);

      switches()[0].viewToModelUpdate(true);

      expect(updates).toEqual([
        { id: doing.id, request: { name: 'Doing', initialState: true, finalState: false } },
      ]);
    });

    it('should make the state final', async () => {
      await setUp(doing);

      switches()[1].viewToModelUpdate(true);

      expect(updates).toEqual([
        { id: doing.id, request: { name: 'Doing', initialState: false, finalState: true } },
      ]);
    });

    it('should not allow to change the flags of the initial state', async () => {
      await setUp(todo);

      expect(switches().map((model) => model.isDisabled)).toEqual([true, true]);
    });

    it('should not allow to change the flags of the only final state', async () => {
      await setUp(done);

      expect(switches().map((model) => model.isDisabled)).toEqual([true, true]);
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
    beforeEach(() => setUp(doing));

    it('should add a target to the state', () => {
      checkboxes()[1].viewToModelUpdate(true);

      expect(changes).toEqual([[todoToDoing, doingToDone]]);
    });

    it('should remove a source from the state', async () => {
      fixture.debugElement
        .query(By.directive(SelectButton))
        .injector.get(NgModel)
        .viewToModelUpdate('incoming');
      await fixture.whenStable();

      checkboxes()[0].viewToModelUpdate(false);

      expect(changes).toEqual([[]]);
    });
  });
});
