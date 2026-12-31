import { EnvironmentProviders, inject, provideAppInitializer } from '@angular/core';
import { Router, Routes } from '@angular/router';
import { catchError, firstValueFrom, of } from 'rxjs';
import { Plugin } from 'app/core/api/generated';
import { AccountService } from 'app/core/api/services/account.service';
import { PluginService } from 'app/core/api/services/plugin.service';
import { AuthService } from 'app/core/auth/auth.service';
import { AppShellComponent } from 'app/core/components/app-shell/app-shell.component';
import { DashboardComponent } from 'app/core/pages/dashboard/dashboard.component';
import { StartupErrorComponent } from 'app/core/pages/startup-error/startup-error.component';
import { Breadcrumb, BREADCRUMB_KEY, RegisteredApp, ShellApp } from 'app/core/routing/app-nav';
import { CORE_PAGES, CorePage, SETTINGS_APP, SETTINGS_PATH } from 'app/core/routing/core-pages';
import { unsavedChangesGuard } from 'app/core/routing/unsaved-changes.guard';
import { authorizedNavItems, registeredPlugins } from 'app/core/utils/functions/nav.utils';
import { PLUGIN_REGISTRY } from 'app/plugin-registry';

const STARTUP_ERROR_ROUTES: Routes = [{ path: '**', component: StartupErrorComponent }];

/**
 * Loads the authorized plugins at startup, once the user is logged in and the account is loaded,
 * and replaces the router configuration. If the account or the plugins cannot be loaded, every path
 * shows the startup error.
 */
export function providePluginRoutes(): EnvironmentProviders {
  return provideAppInitializer(async () => {
    const authService = inject(AuthService);
    const accountService = inject(AccountService);
    const pluginService = inject(PluginService);
    const router = inject(Router);

    await authService.whenAuthenticated();
    await accountService.whenLoaded();

    const account = accountService.account();
    const plugins =
      account &&
      (await firstValueFrom(pluginService.getPlugins().pipe(catchError(() => of(null)))));

    router.resetConfig(plugins ? buildRoutes(plugins, account.permissions) : STARTUP_ERROR_ROUTES);
  });
}

/**
 * Routes for the dashboard, the plugins and the settings. Each plugin and the settings open in the
 * app shell with the sidebar items allowed by the permissions; plugins missing from the registry
 * get no route and the settings exist only with at least one authorized core page. Unknown paths
 * redirect to the dashboard.
 */
export function buildRoutes(
  plugins: Plugin[],
  permissions: readonly string[],
  registry: Record<string, RegisteredApp> = PLUGIN_REGISTRY,
  corePages: CorePage[] = CORE_PAGES,
): Routes {
  const pluginRoutes: Routes = registeredPlugins(plugins, registry).map((p) => ({
    path: p.path,
    component: AppShellComponent,
    data: {
      app: {
        name: p.name,
        icon: p.icon,
        navItems: authorizedNavItems(registry[p.path].navItems, permissions),
      } satisfies ShellApp,
    },
    children: registry[p.path].routes,
  }));
  const settingsPages = authorizedNavItems(corePages, permissions);
  const settingsRoutes: Routes = settingsPages.length
    ? [
        {
          path: SETTINGS_PATH,
          component: AppShellComponent,
          data: { app: { ...SETTINGS_APP, navItems: settingsPages } satisfies ShellApp },
          children: [
            { path: '', redirectTo: settingsPages[0].path, pathMatch: 'full' },
            ...settingsPages.map((page) => ({
              path: page.path,
              data: { [BREADCRUMB_KEY]: { label: page.labelKey } satisfies Breadcrumb },
              loadComponent: page.loadComponent,
              canDeactivate: [unsavedChangesGuard],
            })),
          ],
        },
      ]
    : [];

  return [
    { path: '', component: DashboardComponent, pathMatch: 'full' },
    ...pluginRoutes,
    ...settingsRoutes,
    { path: '**', redirectTo: '' },
  ];
}
