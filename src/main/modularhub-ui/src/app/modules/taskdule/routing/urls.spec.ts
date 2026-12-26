import { UUID } from 'app/core/api/models/uuid';
import { projectTasksUrl } from 'app/modules/taskdule/routing/urls';

describe('taskdule urls', () => {
  it('should build the url of the tasks of a project', () => {
    expect(projectTasksUrl('project-id' as UUID)).toEqual([
      '/taskdule',
      'projects',
      'project-id',
      'tasks',
    ]);
  });
});
