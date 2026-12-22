import { topLevelPath } from 'app/core/utils/functions/route.utils';

describe('route utils', () => {
  describe('topLevelPath', () => {
    it('should return the first segment of the path', () => {
      expect(topLevelPath('/roles')).toBe('roles');
    });

    it('should ignore the nested segments', () => {
      expect(topLevelPath('/users/42/edit')).toBe('users');
    });

    it('should ignore the query and the fragment', () => {
      expect(topLevelPath('/roles?page=2')).toBe('roles');
      expect(topLevelPath('/roles#top')).toBe('roles');
    });

    it('should return an empty string for the root', () => {
      expect(topLevelPath('/')).toBe('');
      expect(topLevelPath('')).toBe('');
    });
  });
});
