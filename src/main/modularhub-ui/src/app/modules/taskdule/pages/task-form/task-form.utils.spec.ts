import { TaskPriority } from 'app/modules/taskdule/api/generated';
import { toTaskCreateRequest } from 'app/modules/taskdule/pages/task-form/task-form.utils';

describe('toTaskCreateRequest', () => {
  it('should trim the name and the description and keep the priority', () => {
    expect(
      toTaskCreateRequest({
        name: ' Cookie banner ',
        description: ' Show it once ',
        priority: TaskPriority.High,
      }),
    ).toEqual({ name: 'Cookie banner', description: 'Show it once', priority: TaskPriority.High });
  });

  it('should leave out a blank description', () => {
    expect(
      toTaskCreateRequest({ name: 'Cookie banner', description: ' ', priority: TaskPriority.Low }),
    ).toEqual({ name: 'Cookie banner', description: undefined, priority: TaskPriority.Low });
  });
});
