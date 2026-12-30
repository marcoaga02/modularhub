import { UUID } from 'app/core/api/models/uuid';
import {
  TaskDetailResponse,
  TaskPriority,
  TaskUserResponse,
  WorkflowStateResponse,
} from 'app/modules/taskdule/api/generated';
import {
  selectableStates,
  taskAudit,
  withAssignee,
} from 'app/modules/taskdule/pages/task-detail/task-detail.utils';

const CREATED_ON = '2026-12-12T10:24:00Z';
const UPDATED_ON = '2026-12-27T16:08:00Z';

const anna = personWith('anna');
const mario = personWith('mario');
const task: TaskDetailResponse = {
  id: 'task-id' as UUID,
  key: 'WEB-1',
  name: 'Cookie banner',
  priority: TaskPriority.Medium,
  state: { id: 'todo-id' as UUID, name: 'To Do' },
  createdOn: CREATED_ON,
  createdBy: mario,
};

function personWith(username: string): TaskUserResponse {
  return { userId: `${username}-id` as UUID, firstname: username, lastname: 'Rossi', username };
}

describe('selectableStates', () => {
  const todo = stateWith('todo');
  const doing = stateWith('doing');
  const done = stateWith('done');
  const states = [todo, doing, done];

  function stateWith(name: string): WorkflowStateResponse {
    return {
      id: `${name}-id` as UUID,
      name,
      initialState: false,
      finalState: false,
      taskCount: 0,
    };
  }

  it('should put the current state before the ones it can move to', () => {
    const transitions = [
      { from: doing.id, to: todo.id },
      { from: doing.id, to: done.id },
      { from: todo.id, to: doing.id },
    ];

    expect(selectableStates({ states, transitions }, doing)).toEqual([doing, todo, done]);
  });

  it('should return only the current state when it has no outgoing transitions', () => {
    const transitions = [{ from: doing.id, to: done.id }];

    expect(selectableStates({ states, transitions }, done)).toEqual([done]);
  });
});

describe('withAssignee', () => {
  it('should add the assignee when missing', () => {
    expect(withAssignee([anna], mario)).toEqual([mario, anna]);
  });

  it('should keep the people when the assignee is one of them', () => {
    expect(withAssignee([anna, mario], { ...mario })).toEqual([anna, mario]);
  });

  it('should keep the people when nobody is assigned', () => {
    expect(withAssignee([anna], undefined)).toEqual([anna]);
  });
});

describe('taskAudit', () => {
  const created = { action: 'created', on: CREATED_ON, by: mario };

  it('should return the creation and the last update', () => {
    expect(taskAudit({ ...task, updatedOn: UPDATED_ON, updatedBy: anna })).toEqual([
      created,
      { action: 'updated', on: UPDATED_ON, by: anna },
    ]);
  });

  it('should return only the creation when the task was never updated', () => {
    expect(taskAudit({ ...task, updatedOn: CREATED_ON, updatedBy: mario })).toEqual([created]);
  });
});
