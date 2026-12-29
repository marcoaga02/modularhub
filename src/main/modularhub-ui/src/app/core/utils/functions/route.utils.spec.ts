import { Data, Route } from '@angular/router';
import { Breadcrumb, ShellContext } from 'app/core/routing/app-nav';
import {
  DataRouteTreeNode,
  findBreadcrumbs,
  findShellRoute,
  topLevelPath,
} from 'app/core/utils/functions/route.utils';

interface TestRoute extends DataRouteTreeNode<TestRoute> {
  name: string;
}

class PageStub {}

function route(name: string, data?: Data, firstChild: TestRoute | null = null): TestRoute {
  return { name, routeConfig: data ? { data } : {}, snapshot: { data: data ?? {} }, firstChild };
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
      const root: TestRoute = { ...route('root'), routeConfig: null };

      expect(findShellRoute(root)).toBeUndefined();
    });
  });

  describe('findBreadcrumbs', () => {
    const tasks: Breadcrumb = { label: 'tasks.title' };
    const task: Breadcrumb = { label: ({ key }) => ({ code: key }) };

    it('should return the declared breadcrumbs from the root to the page', () => {
      const page = route('page', { breadcrumb: { label: 'general.title' } });
      const root = route(
        'root',
        undefined,
        route('settings', { breadcrumb: { label: 'settings.title' } }, page),
      );

      expect(findBreadcrumbs(root)).toEqual([
        { labelKey: 'settings.title' },
        { labelKey: 'general.title' },
      ]);
    });

    const edit = route('edit');
    const lazy: Route = { loadComponent: () => PageStub };

    function withPage(config: Route, firstChild: TestRoute | null): TestRoute {
      return {
        ...route('tasks', undefined, firstChild),
        routeConfig: { ...config, data: { breadcrumb: tasks } },
      };
    }

    function child(path: string, firstChild: TestRoute | null = null): TestRoute {
      return { ...route(path, undefined, firstChild), routeConfig: { path } };
    }

    it.each<[string, Route]>([
      ['a component', { component: PageStub }],
      ['a lazy loaded component', lazy],
      ['a default page', { children: [{ path: '', ...lazy }] }],
      ['a redirect to a child', { children: [{ path: '', redirectTo: 'general' }] }],
    ])('should link a breadcrumb to its own route with %s', (_, config) => {
      const page = withPage(config, edit);

      expect(findBreadcrumbs(page)[0].linkTo).toBe(page);
    });

    it.each<[string, Route, TestRoute | null]>([
      ['is the current page', lazy, null],
      ['has it as default page', { children: [{ path: '', ...lazy }] }, child('')],
      ['redirects to it', { children: [{ path: '', redirectTo: 'general' }] }, child('general')],
    ])('should not link a breadcrumb whose route %s', (_, config, firstChild) => {
      expect(findBreadcrumbs(withPage(config, firstChild))[0].linkTo).toBeUndefined();
    });

    it('should not link a breadcrumb whose route has no page of its own', () => {
      const group: TestRoute = {
        ...route('group', undefined, route('general')),
        routeConfig: {
          data: { breadcrumb: tasks },
          children: [{ path: 'general', loadComponent: () => PageStub }],
        },
      };

      expect(findBreadcrumbs(group)[0].linkTo).toBeUndefined();
    });

    it('should take the element from the resolved data of the route', () => {
      const page: TestRoute = {
        ...route('task', { breadcrumb: task }),
        snapshot: { data: { key: 'MH-1' } },
      };

      expect(findBreadcrumbs(page)).toEqual([{ element: { code: 'MH-1' } }]);
    });

    it('should ignore the breadcrumb inherited by a route that does not declare one', () => {
      const page: TestRoute = { ...route('page'), snapshot: { data: { breadcrumb: tasks } } };

      expect(findBreadcrumbs(route('tasks', { breadcrumb: tasks }, page))).toHaveLength(1);
    });
  });
});
