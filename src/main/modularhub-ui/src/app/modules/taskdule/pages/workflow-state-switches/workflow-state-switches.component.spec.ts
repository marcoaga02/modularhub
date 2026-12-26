import { ComponentFixture, TestBed } from '@angular/core/testing';
import { NgModel } from '@angular/forms';
import { By } from '@angular/platform-browser';
import { provideTranslateService } from '@ngx-translate/core';
import { ToggleSwitch } from 'primeng/toggleswitch';
import { UUID } from 'app/core/api/models/uuid';
import { WorkflowStateResponse } from 'app/modules/taskdule/api/generated';
import {
  WorkflowStateFlags,
  WorkflowStateSwitchesComponent,
} from 'app/modules/taskdule/pages/workflow-state-switches/workflow-state-switches.component';

describe('WorkflowStateSwitchesComponent', () => {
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

  let fixture: ComponentFixture<WorkflowStateSwitchesComponent>;
  let changes: WorkflowStateFlags[];

  async function setUp(state: WorkflowStateResponse) {
    TestBed.configureTestingModule({ providers: [provideTranslateService()] });
    fixture = TestBed.createComponent(WorkflowStateSwitchesComponent);
    fixture.componentRef.setInput('state', state);
    fixture.componentRef.setInput('states', [todo, doing, done]);
    changes = [];
    fixture.componentInstance.flagsChange.subscribe((flags) => changes.push(flags));
    await fixture.whenStable();
  }

  function switches(): NgModel[] {
    return fixture.debugElement
      .queryAll(By.directive(ToggleSwitch))
      .map((debug) => debug.injector.get(NgModel));
  }

  it('should make the state initial', async () => {
    await setUp(doing);

    switches()[0].viewToModelUpdate(true);

    expect(changes).toEqual([{ initialState: true }]);
  });

  it('should make the state final', async () => {
    await setUp(doing);

    switches()[1].viewToModelUpdate(true);

    expect(changes).toEqual([{ finalState: true }]);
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
