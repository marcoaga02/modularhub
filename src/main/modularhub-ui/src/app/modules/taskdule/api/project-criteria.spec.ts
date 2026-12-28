import { ProjectCriteria } from 'app/modules/taskdule/api/project-criteria';

describe('ProjectCriteria', () => {
  it('should sort by name by default', () => {
    expect(new ProjectCriteria().sort).toBe('name');
  });
});
