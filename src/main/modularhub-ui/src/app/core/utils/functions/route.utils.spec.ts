import { Data } from '@angular/router';
import { ShellContext } from 'app/core/routing/app-nav';
import { findShellRoute, RouteTreeNode, topLevelPath } from 'app/core/utils/functions/route.utils';

interface TestRoute extends RouteTreeNode<TestRoute> {
  name: string;
}

function route(name: string, data?: Data, firstChild: TestRoute | null = null): TestRoute {
  return { name, routeConfig: data ? { data } : {}, firstChild };
}

const projectContext: ShellContext = {
  navItems: () => [{ labelKey: 'tasks', icon: 'pi pi-list', path: 'tasks' }],
  back: { labelKey: 'all-projects', icon: 'pi pi-angle-left', path: '/projects' },
};
const taskContext: ShellContext = { ...projectContext, navItems: () => [] };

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

  describe('findShellRoute', () => {
    it('should return undefined when no route declares a shell context', () => {
      const root = route('root', undefined, route('app', { app: {} }, route('page')));

      expect(findShellRoute(root)).toBeUndefined();
    });

    it('should return the route that declares the context, not its children', () => {
      const tasks = route('tasks');
      const project = route('project', { shell: projectContext }, tasks);
      const root = route('root', undefined, route('app', undefined, project));

      expect(findShellRoute(root)).toEqual({ route: project, context: projectContext });
    });

    it('should return the deepest route when more routes declare a context', () => {
      const task = route('task', { shell: taskContext });
      const root = route('root', undefined, route('project', { shell: projectContext }, task));

      expect(findShellRoute(root)).toEqual({ route: task, context: taskContext });
    });

    it('should accept a route without configuration', () => {
      const root: TestRoute = { name: 'root', routeConfig: null, firstChild: null };

      expect(findShellRoute(root)).toBeUndefined();
    });
  });
});
