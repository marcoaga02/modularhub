import { ComponentFixture, TestBed } from '@angular/core/testing';
import { NgModel } from '@angular/forms';
import { By } from '@angular/platform-browser';
import { provideTranslateService } from '@ngx-translate/core';
import { Checkbox } from 'primeng/checkbox';
import { SelectButton } from 'primeng/selectbutton';
import { UUID } from 'app/core/api/models/uuid';
import { WorkflowStateResponse, WorkflowTransition } from 'app/modules/taskdule/api/generated';
import { WorkflowStateTransitionsComponent } from 'app/modules/taskdule/pages/workflow-state-transitions/workflow-state-transitions.component';

describe('WorkflowStateTransitionsComponent', () => {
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

  let fixture: ComponentFixture<WorkflowStateTransitionsComponent>;
  let changes: WorkflowTransition[][];

  beforeEach(async () => {
    TestBed.configureTestingModule({ providers: [provideTranslateService()] });
    fixture = TestBed.createComponent(WorkflowStateTransitionsComponent);
    fixture.componentRef.setInput('state', doing);
    fixture.componentRef.setInput('states', [todo, doing, done]);
    fixture.componentRef.setInput('transitions', [todoToDoing]);
    changes = [];
    fixture.componentInstance.transitionsChange.subscribe((t) => changes.push(t));
    await fixture.whenStable();
  });

  function checkboxes(): NgModel[] {
    return fixture.debugElement
      .queryAll(By.directive(Checkbox))
      .map((debug) => debug.injector.get(NgModel));
  }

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
