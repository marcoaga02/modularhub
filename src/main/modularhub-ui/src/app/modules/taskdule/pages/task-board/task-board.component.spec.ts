import { CdkDrag, CdkDragDrop, CdkDropList } from '@angular/cdk/drag-drop';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { By } from '@angular/platform-browser';
import { provideRouter } from '@angular/router';
import { provideTranslateService } from '@ngx-translate/core';
import { UUID } from 'app/core/api/models/uuid';
import { AccountService } from 'app/core/api/services/account.service';
import {
  TaskPriority,
  TaskResponse,
  WorkflowResponse,
  WorkflowStateResponse,
} from 'app/modules/taskdule/api/generated';
import {
  TaskBoardComponent,
  TaskStateChange,
} from 'app/modules/taskdule/pages/task-board/task-board.component';
import { BoardColumn } from 'app/modules/taskdule/pages/task-board/task-board.utils';

describe('TaskBoardComponent', () => {
  const todo = stateWith('todo-id');
  const doing = stateWith('doing-id');
  const done = stateWith('done-id');
  const workflow: WorkflowResponse = {
    states: [todo, doing, done],
    transitions: [{ from: todo.id, to: doing.id }],
  };
  const task: TaskResponse = {
    id: 'task-id' as UUID,
    key: 'WEB-1',
    name: 'Cookie banner',
    priority: TaskPriority.Medium,
    state: todo,
  };

  let fixture: ComponentFixture<TaskBoardComponent>;
  let changes: TaskStateChange[];

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [TaskBoardComponent],
      providers: [
        provideRouter([]),
        provideTranslateService({ lang: 'en' }),
        { provide: AccountService, useValue: { account: () => null } },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(TaskBoardComponent);
    fixture.componentRef.setInput('tasks', [task]);
    fixture.componentRef.setInput('workflow', workflow);
    changes = [];
    fixture.componentInstance.stateChange.subscribe((change) => changes.push(change));
    await fixture.whenStable();
  });

  function columns(): CdkDropList<BoardColumn>[] {
    return fixture.debugElement
      .queryAll(By.directive(CdkDropList))
      .map((debug) => debug.injector.get(CdkDropList));
  }

  function card(): CdkDrag<TaskResponse> {
    return fixture.debugElement.query(By.directive(CdkDrag)).injector.get(CdkDrag);
  }

  function dropOn(index: number, isPointerOverContainer = true) {
    const container = columns()[index];
    container.dropped.emit({
      item: card(),
      container,
      isPointerOverContainer,
    } as CdkDragDrop<BoardColumn>);
  }

  it('should accept the dragged task only in the states it can move to', () => {
    card().started.emit({ source: card(), event: new MouseEvent('mousemove') });
    fixture.detectChanges();

    expect(columns().map((column) => column.enterPredicate(card(), column))).toEqual([
      true,
      true,
      false,
    ]);
  });

  it('should not allow to drag the tasks when read only', async () => {
    expect(card().disabled).toBe(false);

    fixture.componentRef.setInput('readOnly', true);
    await fixture.whenStable();

    expect(card().disabled).toBe(true);
  });

  it('should emit the new state when the task is dropped in another column', () => {
    dropOn(1);

    expect(changes).toEqual([{ taskId: task.id, state: doing }]);
  });

  it('should emit nothing when the task is dropped in its column', () => {
    dropOn(0);

    expect(changes).toEqual([]);
  });

  it('should emit nothing when the task is dropped outside the last column it entered', () => {
    dropOn(1, false);

    expect(changes).toEqual([]);
  });

  function stateWith(id: string): WorkflowStateResponse {
    return { id: id as UUID, name: id, initialState: false, finalState: false, taskCount: 0 };
  }
});
