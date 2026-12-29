import { UUID } from 'app/core/api/models/uuid';
import {
  TaskPriority,
  TaskResponse,
  WorkflowResponse,
  WorkflowStateResponse,
} from 'app/modules/taskdule/api/generated';
import { boardColumns } from 'app/modules/taskdule/pages/task-board/task-board.utils';

describe('boardColumns', () => {
  const todo = stateWith('todo-id');
  const doing = stateWith('doing-id');
  const done = stateWith('done-id');
  const workflow: WorkflowResponse = {
    states: [todo, doing, done],
    transitions: [{ from: todo.id, to: doing.id }],
  };
  const first = taskWith('first-id', todo);
  const second = taskWith('second-id', done);
  const third = taskWith('third-id', todo);

  function stateWith(id: string): WorkflowStateResponse {
    return { id: id as UUID, name: id, initialState: false, finalState: false, taskCount: 0 };
  }

  function taskWith(id: string, state: WorkflowStateResponse): TaskResponse {
    return { id: id as UUID, key: id, name: id, priority: TaskPriority.Medium, state };
  }

  it('should group the tasks by state, keeping the order of both', () => {
    const columns = boardColumns(workflow, [first, second, third], null);

    expect(columns.map(({ state, tasks }) => [state, tasks])).toEqual([
      [todo, [first, third]],
      [doing, []],
      [done, [second]],
    ]);
  });

  it('should make every column reachable when no task is dragged', () => {
    const columns = boardColumns(workflow, [first], null);

    expect(columns.map(({ reachable }) => reachable)).toEqual([true, true, true]);
  });

  it('should make reachable only the current state of the dragged task and its next ones', () => {
    const columns = boardColumns(workflow, [first], first);

    expect(columns.map(({ reachable }) => reachable)).toEqual([true, true, false]);
  });
});
