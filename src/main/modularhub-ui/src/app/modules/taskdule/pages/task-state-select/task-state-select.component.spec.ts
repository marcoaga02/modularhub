import { ComponentFixture, TestBed } from '@angular/core/testing';
import { NgModel } from '@angular/forms';
import { By } from '@angular/platform-browser';
import { provideTranslateService } from '@ngx-translate/core';
import { Select } from 'primeng/select';
import { UUID } from 'app/core/api/models/uuid';
import { TaskStateResponse, WorkflowStateResponse } from 'app/modules/taskdule/api/generated';
import { TaskStateSelectComponent } from 'app/modules/taskdule/pages/task-state-select/task-state-select.component';

describe('TaskStateSelectComponent', () => {
  const todo: WorkflowStateResponse = {
    id: 'todo-id' as UUID,
    name: 'To Do',
    initialState: true,
    finalState: false,
    taskCount: 1,
  };
  const done: WorkflowStateResponse = {
    id: 'done-id' as UUID,
    name: 'Done',
    initialState: false,
    finalState: true,
    taskCount: 0,
  };

  let fixture: ComponentFixture<TaskStateSelectComponent>;

  beforeEach(async () => {
    TestBed.configureTestingModule({ providers: [provideTranslateService({ lang: 'en' })] });
    fixture = TestBed.createComponent(TaskStateSelectComponent);
    fixture.componentRef.setInput('state', todo);
    fixture.componentRef.setInput('workflow', {
      states: [todo, done],
      transitions: [{ from: todo.id, to: done.id }],
    });
    await fixture.whenStable();
  });

  function select() {
    return fixture.debugElement.query(By.directive(Select));
  }

  it('should not allow to change the state when read only', async () => {
    fixture.componentRef.setInput('readOnly', true);
    await fixture.whenStable();

    expect(select()).toBeNull();
  });

  it('should offer the current state and the ones it can move to', () => {
    expect((select().componentInstance as Select).options).toEqual([todo, done]);
  });

  it('should not allow to change a state without outgoing transitions', async () => {
    fixture.componentRef.setInput('state', done);
    await fixture.whenStable();

    expect(select()).toBeNull();
  });

  it('should emit the chosen state', () => {
    const states: TaskStateResponse[] = [];
    fixture.componentInstance.stateChange.subscribe((state) => states.push(state));

    select().injector.get(NgModel).viewToModelUpdate(done);

    expect(states).toEqual([done]);
  });
});
