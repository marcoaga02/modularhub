import { ApplicationInitStatus, Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { of } from 'rxjs';
import { Mock } from 'vitest';
import { AuthService } from 'app/core/auth/auth.service';
import { Plugin } from 'app/core/api/generated';
import { AccountService } from 'app/core/api/services/account.service';
import { PluginService } from 'app/core/api/services/plugin.service';
import { AppShellComponent } from 'app/core/components/app-shell/app-shell.component';
import { AppNavItem, RegisteredApp } from 'app/core/routing/app-nav';
import {
  buildRoutes,
  FALLBACK_PATH,
  providePluginRoutes,
  SETTINGS_APP,
} from 'app/core/routing/plugin-routes';
import { CorePage } from 'app/core/routing/core-pages';
import { CorePermissions } from 'app/core/utils/constants/permissions';
import { unsavedChangesGuard } from 'app/core/routing/unsaved-changes.guard';

@Component({ template: '' })
class DummyComponent {}

describe('plugin routes', () => {
  const users: Plugin = { path: 'users', name: 'users.name', icon: 'pi pi-users' };
  const reports: Plugin = { path: 'reports', name: 'reports.name', icon: 'pi pi-chart-bar' };
  const unknown: Plugin = { path: 'unknown', name: 'unknown.name', icon: 'pi pi-question' };

  const loadDummy = () => Promise.resolve(DummyComponent);
  const userList: AppNavItem = { labelKey: 'users.list', icon: 'pi pi-users', path: '' };
  const userImport: AppNavItem = {
    labelKey: 'users.import',
    icon: 'pi pi-upload',
    path: 'import',
    permission: 'IMPORT',
  };
  const userRoutes = [{ path: '', component: DummyComponent }];
  const reportRoutes = [{ path: 'monthly', component: DummyComponent }];
  const registry: Record<string, RegisteredApp> = {
    users: { routes: userRoutes, navItems: [userList, userImport] },
    reports: { routes: reportRoutes, navItems: [] },
  };
  const roles: CorePage = {
    path: 'roles',
    labelKey: 'roles.title',
    icon: 'pi pi-shield',
    permission: 'ROLES',
    loadComponent: loadDummy,
  };
  const audit: CorePage = {
    path: 'audit',
    labelKey: 'audit.title',
    icon: 'pi pi-history',
    permission: 'AUDIT',
    loadComponent: loadDummy,
  };

  describe('buildRoutes', () => {
    it('should open every registered plugin in the app shell with its routes', () => {
      const routes = buildRoutes([users, reports], [], registry, []);

      expect(routes.slice(1, -1)).toEqual([
        {
          path: 'users',
          component: AppShellComponent,
          data: { app: { name: 'users.name', icon: 'pi pi-users', navItems: [userList] } },
          children: userRoutes,
        },
        {
          path: 'reports',
          component: AppShellComponent,
          data: { app: { name: 'reports.name', icon: 'pi pi-chart-bar', navItems: [] } },
          children: reportRoutes,
        },
      ]);
    });

    it('should show in the sidebar of a plugin the items allowed by the permissions', () => {
      const [, usersRoute] = buildRoutes([users], ['IMPORT'], registry, []);

      expect(usersRoute.data!['app'].navItems).toEqual([userList, userImport]);
    });

    it('should skip the plugins without registered routes', () => {
      const routes = buildRoutes([unknown, users], [], registry, []);

      expect(routes.map((r) => r.path)).toEqual(['', 'users', '**']);
    });

    it('should open the authorized core pages in the settings, after the plugins', () => {
      const routes = buildRoutes([users], ['AUDIT', 'ROLES'], registry, [roles, audit]);

      expect(routes.at(-2)).toEqual({
        path: 'settings',
        component: AppShellComponent,
        data: { app: { ...SETTINGS_APP, navItems: [roles, audit] } },
        children: [
          { path: '', redirectTo: 'roles', pathMatch: 'full' },
          { path: 'roles', loadComponent: loadDummy, canDeactivate: [unsavedChangesGuard] },
          { path: 'audit', loadComponent: loadDummy, canDeactivate: [unsavedChangesGuard] },
        ],
      });
    });

    it('should keep in the settings only the core pages allowed by the permissions', () => {
      const routes = buildRoutes([users], ['AUDIT'], registry, [roles, audit]);

      expect(routes.at(-2)!.data!['app'].navItems).toEqual([audit]);
    });

    it('should not create the settings when the user cannot open any core page', () => {
      const routes = buildRoutes([users], [], registry, [roles]);

      expect(routes.map((r) => r.path)).toEqual(['', 'users', '**']);
    });

    it('should redirect the empty and unknown paths to the first plugin', () => {
      const routes = buildRoutes([reports, users], ['ROLES'], registry, [roles]);

      expect(routes[0]).toEqual({ path: '', redirectTo: 'reports', pathMatch: 'full' });
      expect(routes.at(-1)).toEqual({ path: '**', redirectTo: 'reports' });
    });

    it('should redirect to the settings when there are no plugins', () => {
      const routes = buildRoutes([], ['ROLES'], registry, [roles]);

      expect(routes.at(0)).toEqual({ path: '', redirectTo: 'settings', pathMatch: 'full' });
      expect(routes.at(-1)).toEqual({ path: '**', redirectTo: 'settings' });
    });

    it('should redirect to the fallback path when there are no plugins nor settings', () => {
      const routes = buildRoutes([], [], registry, [roles]);

      expect(routes).toEqual([
        { path: '', redirectTo: FALLBACK_PATH, pathMatch: 'full' },
        { path: '**', redirectTo: FALLBACK_PATH },
      ]);
    });
  });

  describe('providePluginRoutes', () => {
    const userManagement: Plugin = { ...users, path: 'user-management' };
    let authService: { whenAuthenticated: Mock };
    let pluginService: { getPlugins: Mock };

    beforeEach(() => {
      authService = { whenAuthenticated: vi.fn().mockResolvedValue(undefined) };
      pluginService = { getPlugins: vi.fn().mockReturnValue(of([userManagement, unknown])) };
    });

    async function installRoutes(accountService: object) {
      TestBed.configureTestingModule({
        providers: [
          provideRouter([]),
          providePluginRoutes(),
          { provide: AuthService, useValue: authService },
          { provide: AccountService, useValue: accountService },
          { provide: PluginService, useValue: pluginService },
        ],
      });
      await TestBed.inject(ApplicationInitStatus).donePromise;
      return TestBed.inject(Router).config.map((r) => r.path);
    }

    it('should load the plugins after the account and install their routes', async () => {
      const accountService = {
        whenLoaded: vi.fn().mockResolvedValue(undefined),
        account: () => ({ permissions: [] }),
      };

      const paths = await installRoutes(accountService);

      expect(authService.whenAuthenticated.mock.invocationCallOrder[0]).toBeLessThan(
        accountService.whenLoaded.mock.invocationCallOrder[0],
      );
      expect(accountService.whenLoaded.mock.invocationCallOrder[0]).toBeLessThan(
        pluginService.getPlugins.mock.invocationCallOrder[0],
      );
      expect(paths).toEqual(['', 'user-management', '**']);
    });

    it('should install the core pages allowed by the account permissions', async () => {
      const accountService = {
        whenLoaded: vi.fn().mockResolvedValue(undefined),
        account: () => ({ permissions: [CorePermissions.ROLE_MANAGEMENT] }),
      };

      expect(await installRoutes(accountService)).toEqual([
        '',
        'user-management',
        'settings',
        '**',
      ]);
    });

    it('should install no core pages when the account is not loaded', async () => {
      const accountService = {
        whenLoaded: vi.fn().mockResolvedValue(undefined),
        account: () => null,
      };

      expect(await installRoutes(accountService)).toEqual(['', 'user-management', '**']);
    });
  });
});
