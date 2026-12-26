import { ComponentFixture, TestBed } from '@angular/core/testing';
import { By } from '@angular/platform-browser';
import { provideTranslateService, TranslateService } from '@ngx-translate/core';
import { Button } from 'primeng/button';
import { Language } from 'app/core/api/generated';
import { UUID } from 'app/core/api/models/uuid';
import {
  DefaultWorkflowStateResponse,
  WorkflowTransition,
} from 'app/modules/taskdule/api/generated';
import {
  DefaultWorkflowStateEditorComponent,
  DefaultWorkflowStateUpdate,
} from 'app/modules/taskdule/pages/default-workflow-state-editor/default-workflow-state-editor.component';
import { DefaultWorkflowStateNamesComponent } from 'app/modules/taskdule/pages/default-workflow-state-names/default-workflow-state-names.component';
import { WorkflowStateSwitchesComponent } from 'app/modules/taskdule/pages/workflow-state-switches/workflow-state-switches.component';
import { WorkflowStateTransitionsComponent } from 'app/modules/taskdule/pages/workflow-state-transitions/workflow-state-transitions.component';

describe('DefaultWorkflowStateEditorComponent', () => {
  const EDIT_NAMES = 'modules.taskdule.pages.default-workflow-state-editor.edit-names';
  const CANCEL = 'general.button.label.cancel';
  const SAVE = 'general.button.label.save';
  const DELETE = 'general.button.label.delete';
  const todo = stateWith('To do', 'Da fare', true);
  const doing = stateWith('Doing', 'In corso');
  const done = stateWith('Done', 'Fatto', false, true);
  const todoToDoing: WorkflowTransition = { from: todo.id, to: doing.id };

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

  let fixture: ComponentFixture<DefaultWorkflowStateEditorComponent>;
  let updates: DefaultWorkflowStateUpdate[];
  let removed: DefaultWorkflowStateResponse[];
  let changes: WorkflowTransition[][];

  async function setUp(state: DefaultWorkflowStateResponse) {
    TestBed.configureTestingModule({ providers: [provideTranslateService()] });
    TestBed.inject(TranslateService).use('it');
    fixture = TestBed.createComponent(DefaultWorkflowStateEditorComponent);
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

  function namesPanel(): DefaultWorkflowStateNamesComponent {
    return fixture.debugElement.query(By.directive(DefaultWorkflowStateNamesComponent))
      .componentInstance;
  }

  function switchesPanel(): WorkflowStateSwitchesComponent {
    return fixture.debugElement.query(By.directive(WorkflowStateSwitchesComponent))
      .componentInstance;
  }

  function transitionsPanel(): WorkflowStateTransitionsComponent {
    return fixture.debugElement.query(By.directive(WorkflowStateTransitionsComponent))
      .componentInstance;
  }

  function button(label: string): Button | undefined {
    return fixture.debugElement
      .queryAll(By.directive(Button))
      .map((debug) => debug.componentInstance as Button)
      .find((button) => button.label === label);
  }

  async function click(label: string) {
    button(label)!.onClick.emit(new MouseEvent('click'));
    await fixture.whenStable();
  }

  async function typeNames(en: string, it: string) {
    namesPanel().names.set({ en, it });
    await fixture.whenStable();
  }

  async function setState(state: DefaultWorkflowStateResponse) {
    fixture.componentRef.setInput('state', state);
    await fixture.whenStable();
  }

  describe('names', () => {
    beforeEach(() => setUp(doing));

    it('should show the names read only until asked to edit them', async () => {
      expect(namesPanel().readonly()).toBe(true);
      expect(namesPanel().names()).toEqual({ en: 'Doing', it: 'In corso' });

      await click(EDIT_NAMES);

      expect(namesPanel().readonly()).toBe(false);
    });

    it('should save the typed names keeping the type of the state', async () => {
      await click(EDIT_NAMES);
      await typeNames(' In progress ', 'In corso');

      await click(SAVE);

      expect(updates).toEqual([
        {
          id: doing.id,
          request: {
            translations: [
              { language: Language.En, name: 'In progress' },
              { language: Language.It, name: 'In corso' },
            ],
            initialState: false,
            finalState: false,
          },
        },
      ]);
    });

    it('should not allow to save until a name is changed', async () => {
      await click(EDIT_NAMES);

      expect(button(SAVE)!.disabled).toBe(true);
    });

    it('should not allow to save a blank or duplicate name and show why', async () => {
      await click(EDIT_NAMES);
      await typeNames('done', ' ');

      expect(button(SAVE)!.disabled).toBe(true);
      expect(namesPanel().errors()).toEqual({ en: 'duplicate-name', it: 'name-required' });
    });

    it('should discard the typed names when cancelled', async () => {
      await click(EDIT_NAMES);
      await typeNames('In progress', 'In corso');

      await click(CANCEL);

      expect(namesPanel().readonly()).toBe(true);
      expect(namesPanel().names()).toEqual({ en: 'Doing', it: 'In corso' });
      expect(updates).toEqual([]);
    });

    it('should close the names once saved', async () => {
      await click(EDIT_NAMES);

      await setState(stateWith('In progress', 'In corso'));

      expect(namesPanel().readonly()).toBe(true);
    });

    it('should keep the typed names when the state is reloaded with the same names', async () => {
      await click(EDIT_NAMES);
      await typeNames('In progress', 'In corso');

      await setState({ ...doing, finalState: true });

      expect(namesPanel().readonly()).toBe(false);
      expect(namesPanel().names()).toEqual({ en: 'In progress', it: 'In corso' });
    });

    it('should discard the typed names when another state is shown', async () => {
      await click(EDIT_NAMES);
      await typeNames('In progress', 'In corso');

      await setState(done);

      expect(namesPanel().readonly()).toBe(true);
      expect(namesPanel().names()).toEqual({ en: 'Done', it: 'Fatto' });
    });

    it('should have unsaved changes only while the names are changed', async () => {
      await click(EDIT_NAMES);
      expect(fixture.componentInstance.hasChanges()).toBe(false);

      await typeNames('In progress', 'In corso');

      expect(fixture.componentInstance.hasChanges()).toBe(true);
    });
  });

  describe('flags', () => {
    it('should update the state with the changed flag keeping its names', async () => {
      await setUp(doing);

      switchesPanel().flagsChange.emit({ finalState: true });

      expect(updates).toEqual([
        {
          id: doing.id,
          request: { translations: doing.translations, initialState: false, finalState: true },
        },
      ]);
    });

    it('should give the switches the states named in the current language', async () => {
      await setUp(doing);

      expect(switchesPanel().state()).toEqual({
        id: doing.id,
        name: 'In corso',
        initialState: false,
        finalState: false,
        taskCount: 0,
      });
      expect(
        switchesPanel()
          .states()
          .map((state) => state.name),
      ).toEqual(['Da fare', 'In corso', 'Fatto']);
    });
  });

  describe('delete', () => {
    it('should ask to delete the state', async () => {
      await setUp(doing);

      await click(DELETE);

      expect(removed).toEqual([doing]);
    });

    it('should not allow to delete the initial state', async () => {
      await setUp(todo);

      expect(button(DELETE)!.disabled).toBe(true);
    });
  });

  describe('transitions', () => {
    it('should pass on the changed transitions', async () => {
      await setUp(doing);

      transitionsPanel().transitionsChange.emit([]);

      expect(changes).toEqual([[]]);
    });
  });
});
