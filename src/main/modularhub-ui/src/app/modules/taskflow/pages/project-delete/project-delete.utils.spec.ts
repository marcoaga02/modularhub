import { matchesProjectName } from 'app/modules/taskflow/pages/project-delete/project-delete.utils';

describe('matchesProjectName', () => {
  it('should match the exact name', () => {
    expect(matchesProjectName('ModularHub', 'ModularHub')).toBe(true);
  });

  it('should ignore the surrounding spaces', () => {
    expect(matchesProjectName('  ModularHub ', 'ModularHub')).toBe(true);
  });

  it('should not match a name with different case', () => {
    expect(matchesProjectName('modularhub', 'ModularHub')).toBe(false);
  });

  it('should not match a part of the name', () => {
    expect(matchesProjectName('Modular', 'ModularHub')).toBe(false);
  });

  it('should not match an empty text', () => {
    expect(matchesProjectName('', 'ModularHub')).toBe(false);
  });
});
