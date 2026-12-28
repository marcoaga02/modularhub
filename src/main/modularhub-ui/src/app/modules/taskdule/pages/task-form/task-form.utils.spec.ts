import { UUID } from 'app/core/api/models/uuid';
import { TaskAssigneeResponse, TaskPriority } from 'app/modules/taskdule/api/generated';
import {
  TaskFormValue,
  toAssigneeOptions,
  toTaskCreateRequest,
} from 'app/modules/taskdule/pages/task-form/task-form.utils';

describe('toTaskCreateRequest', () => {
  const value: TaskFormValue = {
    name: 'Cookie banner',
    description: 'Show it once',
    priority: TaskPriority.High,
    assigneeId: 'mario-id' as UUID,
  };

  it('should trim the name and the description and keep the priority and the assignee', () => {
    expect(
      toTaskCreateRequest({ ...value, name: ' Cookie banner ', description: ' Show it once ' }),
    ).toEqual({
      name: 'Cookie banner',
      description: 'Show it once',
      priority: TaskPriority.High,
      assigneeId: 'mario-id',
    });
  });

  it('should leave out a blank description', () => {
    expect(toTaskCreateRequest({ ...value, description: ' ' }).description).toBeUndefined();
  });

  it('should leave out the assignee when nobody is chosen', () => {
    expect(toTaskCreateRequest({ ...value, assigneeId: null }).assigneeId).toBeUndefined();
  });
});

describe('toAssigneeOptions', () => {
  const mario: TaskAssigneeResponse = {
    userId: 'mario-id' as UUID,
    firstname: 'Mario',
    lastname: 'Rossi',
    username: 'supermario',
  };

  it('should put the option without assignee before the people', () => {
    expect(toAssigneeOptions([mario], 'Unassigned')).toEqual([
      { value: null, label: 'Unassigned', searchText: 'Unassigned' },
      {
        value: 'mario-id',
        label: 'Mario Rossi',
        searchText: 'Mario Rossi\nRossi Mario\nsupermario',
        assignee: mario,
      },
    ]);
  });
});
