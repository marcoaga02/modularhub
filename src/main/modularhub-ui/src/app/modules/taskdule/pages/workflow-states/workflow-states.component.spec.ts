import { CdkDrag, CdkDragDrop, CdkDropList } from '@angular/cdk/drag-drop';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { By } from '@angular/platform-browser';
import { provideTranslateService } from '@ngx-translate/core';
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
    return { id: `${name}-id` as UUID, name, initialState, finalState, taskCount: 0 };
  }

  let fixture: ComponentFixture<WorkflowStatesComponent>;
  let selected: UUID[];
  let reorders: WorkflowStateResponse[][];

  async function setUp(canManage = true) {
    TestBed.configureTestingModule({ providers: [provideTranslateService()] });
    fixture = TestBed.createComponent(WorkflowStatesComponent);
    fixture.componentRef.setInput('states', [todo, doing, done]);
    fixture.componentRef.setInput('transitions', []);
    fixture.componentRef.setInput('canManage', canManage);
    selected = [];
    reorders = [];
    fixture.componentInstance.selectState.subscribe((id) => selected.push(id));
    fixture.componentInstance.reorder.subscribe((states) => reorders.push(states));
    await fixture.whenStable();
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

  describe('read only', () => {
    beforeEach(() => setUp(false));

    it('should not allow to reorder states', () => {
      expect(dropList().disabled).toBe(true);
    });
  });
});
