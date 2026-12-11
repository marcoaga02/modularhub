import { ApplicationInitStatus, Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideRouter, Route, Router } from '@angular/router';
import { of } from 'rxjs';
import { Mock } from 'vitest';
import { AuthService } from 'app/core/auth/auth.service';
import { Plugin } from 'app/core/api/generated';
import { AccountService } from 'app/core/api/services/account.service';
import { PluginService } from 'app/core/api/services/plugin.service';
import { buildRoutes, FALLBACK_PATH, providePluginRoutes } from 'app/core/routing/plugin-routes';
import { CorePage } from 'app/core/routing/core-pages';
import { CorePermissions } from 'app/core/utils/constants/permissions';
import { unsavedChangesGuard } from 'app/core/routing/unsaved-changes.guard';

@Component({ template: '' })
class DummyComponent {}

describe('plugin routes', () => {
  const users: Plugin = {
    path: 'users',
    name: 'users',
    description: 'users.description',
    icon: 'pi pi-users',
  };
  const reports: Plugin = {
    path: 'reports',
    name: 'reports',
    description: 'reports.description',
    icon: 'pi pi-chart-bar',
  };
  const unknown: Plugin = {
    path: 'unknown',
    name: 'unknown',
    description: 'unknown.description',
    icon: 'pi pi-question',
  };

  const loadDummy = () => Promise.resolve(DummyComponent);
  const registry: Record<string, Route['loadComponent']> = {
    users: loadDummy,
    reports: loadDummy,
  };
  const roles: CorePage = {
    path: 'roles',
    title: 'roles.title',
    icon: 'pi pi-shield',
    permission: 'ROLES',
    loadComponent: loadDummy,
  };

  describe('buildRoutes', () => {
    it('should create a lazy route for every registered plugin', () => {
      const routes = buildRoutes([users, reports], [], registry);

      expect(routes.slice(1, -1)).toEqual([
        {
          path: 'users',
          loadComponent: loadDummy,
          canDeactivate: [unsavedChangesGuard],
          data: { title: 'users.description' },
        },
        {
          path: 'reports',
          loadComponent: loadDummy,
          canDeactivate: [unsavedChangesGuard],
          data: { title: 'reports.description' },
        },
      ]);
    });

    it('should skip the plugins without a registered component', () => {
      const routes = buildRoutes([unknown, users], [], registry);

      expect(routes.map((r) => r.path)).toEqual(['', 'users', '**']);
    });

    it('should redirect the empty and unknown paths to the first plugin', () => {
      const routes = buildRoutes([reports, users], [roles], registry);

      expect(routes[0]).toEqual({ path: '', redirectTo: 'reports', pathMatch: 'full' });
      expect(routes.at(-1)).toEqual({ path: '**', redirectTo: 'reports' });
    });

    it('should create a lazy route for every core page after the plugins', () => {
      const routes = buildRoutes([users], [roles], registry);

      expect(routes.slice(1, -1)).toEqual([
        {
          path: 'users',
          loadComponent: loadDummy,
          canDeactivate: [unsavedChangesGuard],
          data: { title: 'users.description' },
        },
        {
          path: 'roles',
          loadComponent: loadDummy,
          canDeactivate: [unsavedChangesGuard],
          data: { title: 'roles.title' },
        },
      ]);
    });

    it('should redirect to the first core page when there are no plugins', () => {
      const routes = buildRoutes([], [roles], registry);

      expect(routes.at(0)).toEqual({ path: '', redirectTo: 'roles', pathMatch: 'full' });
      expect(routes.at(-1)).toEqual({ path: '**', redirectTo: 'roles' });
    });

    it('should redirect to the fallback path when there are no plugins nor core pages', () => {
      const routes = buildRoutes([], [], registry);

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

      expect(await installRoutes(accountService)).toEqual(['', 'user-management', 'roles', '**']);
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
