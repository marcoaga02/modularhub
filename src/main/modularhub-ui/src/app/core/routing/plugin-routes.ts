import { EnvironmentProviders, inject, provideAppInitializer } from '@angular/core';
import { Router, Routes } from '@angular/router';
import { firstValueFrom, retry } from 'rxjs';
import { Plugin } from 'app/core/api/generated';
import { AccountService } from 'app/core/api/services/account.service';
import { PluginService } from 'app/core/api/services/plugin.service';
import { AuthService } from 'app/core/auth/auth.service';
import { AppShellComponent } from 'app/core/components/app-shell/app-shell.component';
import { RegisteredApp, ShellApp } from 'app/core/routing/app-nav';
import { CORE_PAGES, CorePage, SETTINGS_PATH } from 'app/core/routing/core-pages';
import { unsavedChangesGuard } from 'app/core/routing/unsaved-changes.guard';
import { MAX_RETRY_ATTEMPTS, RETRY_DELAY_MS } from 'app/core/utils/constants/retry';
import { authorizedNavItems } from 'app/core/utils/functions/nav.utils';
import { PLUGIN_REGISTRY } from 'app/plugin-registry';

export const FALLBACK_PATH = 'dashboard';

export const SETTINGS_APP: Omit<ShellApp, 'navItems'> = {
  name: 'core.routing.settings',
  icon: 'pi pi-cog',
};

/**
 * Loads the authorized plugins at startup, once the user is logged in and the account is loaded,
 * and replaces the router configuration.
 */
export function providePluginRoutes(): EnvironmentProviders {
  return provideAppInitializer(async () => {
    const authService = inject(AuthService);
    const accountService = inject(AccountService);
    const pluginService = inject(PluginService);
    const router = inject(Router);

    await authService.whenAuthenticated();
    await accountService.whenLoaded();

    const plugins = await firstValueFrom(
      pluginService.getPlugins().pipe(retry({ count: MAX_RETRY_ATTEMPTS, delay: RETRY_DELAY_MS })),
    );

    router.resetConfig(buildRoutes(plugins, accountService.account()?.permissions ?? []));
  });
}

/**
 * Routes for the plugins and the settings. Each plugin and the settings open in the app shell with
 * the sidebar items allowed by the permissions; plugins missing from the registry get no route and
 * the settings exist only with at least one authorized core page. The root and unknown paths
 * redirect to the first plugin, then to the settings, then to the fallback.
 */
export function buildRoutes(
  plugins: Plugin[],
  permissions: readonly string[],
  registry: Record<string, RegisteredApp> = PLUGIN_REGISTRY,
  corePages: CorePage[] = CORE_PAGES,
): Routes {
  const pluginRoutes: Routes = plugins
    .filter((p) => registry[p.path])
    .map((p) => ({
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
              loadComponent: page.loadComponent,
              canDeactivate: [unsavedChangesGuard],
            })),
          ],
        },
      ]
    : [];
  const defaultPath = pluginRoutes[0]?.path ?? settingsRoutes[0]?.path ?? FALLBACK_PATH;

  return [
    { path: '', redirectTo: defaultPath, pathMatch: 'full' },
    ...pluginRoutes,
    ...settingsRoutes,
    { path: '**', redirectTo: defaultPath },
  ];
}
