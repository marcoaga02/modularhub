import { ComponentFixture, TestBed } from '@angular/core/testing';
import { NgModel } from '@angular/forms';
import { By } from '@angular/platform-browser';
import { provideTranslateService } from '@ngx-translate/core';
import { Button } from 'primeng/button';
import { UUID } from 'app/core/api/models/uuid';
import { ClickToEditDirective } from 'app/core/utils/directives/click-to-edit.directive';
import { WorkflowStateResponse, WorkflowTransition } from 'app/modules/taskdule/api/generated';
import { TextEditorComponent } from 'app/modules/taskdule/pages/text-editor/text-editor.component';
import {
  WorkflowStateEditorComponent,
  WorkflowStateUpdate,
} from 'app/modules/taskdule/pages/workflow-state-editor/workflow-state-editor.component';
import { WorkflowStateSwitchesComponent } from 'app/modules/taskdule/pages/workflow-state-switches/workflow-state-switches.component';
import { WorkflowStateTransitionsComponent } from 'app/modules/taskdule/pages/workflow-state-transitions/workflow-state-transitions.component';

describe('WorkflowStateEditorComponent', () => {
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

  function nameEditor(): TextEditorComponent | undefined {
    return fixture.debugElement.query(By.directive(TextEditorComponent))?.componentInstance;
  }

  async function startRename() {
    fixture.debugElement
      .query(By.directive(ClickToEditDirective))
      .injector.get(ClickToEditDirective)
      .appClickToEdit.emit();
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

    it('should rename the state keeping its flags', async () => {
      await startRename();

      nameEditor()!.save.emit('In progress');

      expect(updates).toEqual([
        {
          id: doing.id,
          request: { name: 'In progress', initialState: false, finalState: false },
        },
      ]);
    });

    it('should close the name field only once the state is renamed', async () => {
      await startRename();
      nameEditor()!.save.emit('In progress');
      await fixture.whenStable();
      expect(nameEditor()).toBeDefined();

      fixture.componentRef.setInput('state', { ...doing, name: 'In progress' });
      await fixture.whenStable();

      expect(nameEditor()).toBeUndefined();
    });

    it('should close the name field when cancelled', async () => {
      await startRename();

      nameEditor()!.cancelled.emit();
      await fixture.whenStable();

      expect(nameEditor()).toBeUndefined();
      expect(updates).toEqual([]);
    });

    it('should have changes only while the typed name is different', async () => {
      await startRename();
      expect(fixture.componentInstance.hasChanges()).toBe(false);

      fixture.debugElement
        .query(By.directive(NgModel))
        .injector.get(NgModel)
        .viewToModelUpdate('In progress');

      expect(fixture.componentInstance.hasChanges()).toBe(true);
    });

    it('should refuse only the name of another state', async () => {
      await startRename();
      const validate = nameEditor()!.validate()!;

      expect(validate('done')).toBeDefined();
      expect(validate('doing')).toBeUndefined();
      expect(validate('In progress')).toBeUndefined();
    });

    it('should discard the rename when another state is shown', async () => {
      await startRename();

      fixture.componentRef.setInput('state', done);
      await fixture.whenStable();

      expect(nameEditor()).toBeUndefined();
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
