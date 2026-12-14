import { ProjectCriteria } from 'app/modules/taskflow/api/project-criteria';

describe('ProjectCriteria', () => {
  it('should sort by name by default', () => {
    expect(new ProjectCriteria().sort).toBe('name');
  });

  it('should send the filter text', () => {
    const params = new ProjectCriteria(0, 20, { text: 'web' }).toParams();

    expect(params.get('text')).toBe('web');
  });
});
