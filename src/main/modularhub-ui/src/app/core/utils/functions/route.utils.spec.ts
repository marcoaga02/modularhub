import { deepestTitle, RouteNode, topLevelPath } from 'app/core/utils/functions/route.utils';

describe('route utils', () => {
  function route(data: RouteNode['data'], firstChild: RouteNode | null = null): RouteNode {
    return { data, firstChild };
  }

  describe('deepestTitle', () => {
    it('should return the title of a route without children', () => {
      expect(deepestTitle(route({ title: 'roles' }))).toBe('roles');
    });

    it('should return the title of the deepest child route', () => {
      const root = route({}, route({ title: 'roles' }, route({ title: 'role detail' })));

      expect(deepestTitle(root)).toBe('role detail');
    });

    it('should not fall back to a parent title when the deepest route has none', () => {
      const root = route({ title: 'roles' }, route({}));

      expect(deepestTitle(root)).toBeUndefined();
    });

    it('should return undefined when no route has a title', () => {
      expect(deepestTitle(route({}, route({})))).toBeUndefined();
    });
  });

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
