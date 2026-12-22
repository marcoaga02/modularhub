import { Plugin } from 'app/core/api/generated';
import { AppNavItem, RegisteredApp } from 'app/core/routing/app-nav';
import { authorizedNavItems, registeredPlugins } from 'app/core/utils/functions/nav.utils';

describe('nav utils', () => {
  describe('authorizedNavItems', () => {
    const projects: AppNavItem = { labelKey: 'projects', icon: 'pi pi-folder', path: '' };
    const workflow: AppNavItem = {
      labelKey: 'workflow',
      icon: 'pi pi-sitemap',
      path: 'workflow',
      permission: 'WORKFLOW',
    };
    const reports: AppNavItem = {
      labelKey: 'reports',
      icon: 'pi pi-chart-bar',
      path: 'reports',
      permission: 'REPORTS',
    };

    it('should keep the items whose permission the user has, in the declared order', () => {
      expect(authorizedNavItems([workflow, reports], ['REPORTS', 'WORKFLOW'])).toEqual([
        workflow,
        reports,
      ]);
      expect(authorizedNavItems([workflow, reports], ['REPORTS', 'OTHER'])).toEqual([reports]);
    });

    it('should keep the items without a permission even when the user has none', () => {
      expect(authorizedNavItems([projects, workflow], [])).toEqual([projects]);
    });
  });

  describe('registeredPlugins', () => {
    const users: Plugin = { path: 'users', name: 'users.name' };
    const reports: Plugin = { path: 'reports', name: 'reports.name' };
    const unknown: Plugin = { path: 'unknown', name: 'unknown.name' };
    const registry: Record<string, RegisteredApp> = {
      users: { routes: [], navItems: [] },
      reports: { routes: [], navItems: [] },
    };

    it('should keep only the plugins with routes in the registry, in the received order', () => {
      expect(registeredPlugins([reports, unknown, users], registry)).toEqual([reports, users]);
    });
  });
});
