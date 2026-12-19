import { CdkDrag, CdkDragDrop, CdkDropList } from '@angular/cdk/drag-drop';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { NgModel } from '@angular/forms';
import { By } from '@angular/platform-browser';
import { provideTranslateService } from '@ngx-translate/core';
import { Button } from 'primeng/button';
import { InputText } from 'primeng/inputtext';
import { UUID } from 'app/core/api/models/uuid';
import { WorkflowStateResponse } from 'app/modules/taskdule/api/generated';
import { WorkflowStatesComponent } from 'app/modules/taskdule/pages/workflow-states/workflow-states.component';

describe('WorkflowStatesComponent', () => {
  const todo = stateWith('To do', true);
  const doing = stateWith('Doing');
  const done = stateWith('Done', false, true);

  function stateWith(
    name: string,
    initialState = false,
    finalState = false,
  ): WorkflowStateResponse {
    return { id: `${name}-id` as UUID, name, initialState, finalState };
  }

  let fixture: ComponentFixture<WorkflowStatesComponent>;
  let selected: UUID[];
  let created: string[];
  let reorders: WorkflowStateResponse[][];

  async function setUp(canManage = true) {
    TestBed.configureTestingModule({ providers: [provideTranslateService()] });
    fixture = TestBed.createComponent(WorkflowStatesComponent);
    fixture.componentRef.setInput('states', [todo, doing, done]);
    fixture.componentRef.setInput('transitions', []);
    fixture.componentRef.setInput('canManage', canManage);
    selected = [];
    created = [];
    reorders = [];
    fixture.componentInstance.selectState.subscribe((id) => selected.push(id));
    fixture.componentInstance.create.subscribe((name) => created.push(name));
    fixture.componentInstance.reorder.subscribe((states) => reorders.push(states));
    await fixture.whenStable();
  }

  function newStateInput() {
    return fixture.debugElement.query(By.directive(InputText));
  }

  async function typeNewState(name: string) {
    newStateInput().injector.get(NgModel).viewToModelUpdate(name);
    await fixture.whenStable();
  }

  function addButton(): Button {
    return fixture.debugElement.query(By.directive(Button)).componentInstance;
  }

  function dropList(): CdkDropList {
    return fixture.debugElement.query(By.directive(CdkDropList)).injector.get(CdkDropList);
  }

  function drop(previousIndex: number, currentIndex: number) {
    dropList().dropped.emit({ previousIndex, currentIndex } as CdkDragDrop<unknown>);
  }

  describe('select', () => {
    beforeEach(() => setUp());

    it('should select the clicked state', () => {
      fixture.debugElement.queryAll(By.directive(CdkDrag))[1].triggerEventHandler('click');

      expect(selected).toEqual([doing.id]);
    });
  });

  describe('reorder', () => {
    beforeEach(() => setUp());

    it('should send the states in the order they are dropped', () => {
      drop(0, 2);

      expect(reorders).toEqual([[doing, done, todo]]);
    });

    it('should not reorder when a state is dropped where it was', () => {
      drop(1, 1);

      expect(reorders).toEqual([]);
    });
  });

  describe('create', () => {
    beforeEach(() => setUp());

    it('should create a state with the typed name', async () => {
      await typeNewState(' Review ');

      addButton().onClick.emit(new MouseEvent('click'));

      expect(created).toEqual(['Review']);
    });

    it('should create a state on enter', async () => {
      await typeNewState('Review');

      newStateInput().triggerEventHandler('keydown.enter');

      expect(created).toEqual(['Review']);
    });

    it('should not create a state with a blank name', async () => {
      await typeNewState('  ');

      newStateInput().triggerEventHandler('keydown.enter');

      expect(created).toEqual([]);
      expect(addButton().disabled).toBe(true);
    });

    it('should not create a state with the name of another one', async () => {
      await typeNewState('doing');

      newStateInput().triggerEventHandler('keydown.enter');

      expect(created).toEqual([]);
      expect(addButton().disabled).toBe(true);
    });
  });

  describe('read only', () => {
    beforeEach(() => setUp(false));

    it('should not allow to create or reorder states', () => {
      expect(newStateInput()).toBeNull();
      expect(dropList().disabled).toBe(true);
    });
  });
});
