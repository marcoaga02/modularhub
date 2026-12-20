import { EnvironmentProviders, inject, provideAppInitializer } from '@angular/core';
import { Route, Router, Routes } from '@angular/router';
import { firstValueFrom, retry } from 'rxjs';
import { Plugin } from 'app/core/api/generated';
import { AccountService } from 'app/core/api/services/account.service';
import { PluginService } from 'app/core/api/services/plugin.service';
import { AuthService } from 'app/core/auth/auth.service';
import { authorizedCorePages, CorePage } from 'app/core/routing/core-pages';
import { unsavedChangesGuard } from 'app/core/routing/unsaved-changes.guard';
import { MAX_RETRY_ATTEMPTS, RETRY_DELAY_MS } from 'app/core/utils/constants/retry';
import { PLUGIN_REGISTRY } from 'app/plugin-registry';

export const FALLBACK_PATH = 'dashboard';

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

    const permissions = accountService.account()?.permissions ?? [];
    router.resetConfig(buildRoutes(plugins, authorizedCorePages(permissions)));
  });
}

/**
 * Routes for the plugins and the core pages. Each plugin lazy loads the routes of its module, which
 * inherit its title; plugins missing from the registry get no route. The root and unknown paths
 * redirect to the first plugin, then to the first core page, then to the fallback.
 */
export function buildRoutes(
  plugins: Plugin[],
  corePages: CorePage[],
  registry: Record<string, Route['loadChildren']> = PLUGIN_REGISTRY,
): Routes {
  const defaultPath = plugins[0]?.path ?? corePages[0]?.path ?? FALLBACK_PATH;
  const pluginRoutes: Routes = plugins
    .filter((p) => registry[p.path])
    .map((p) => ({
      path: p.path,
      loadChildren: registry[p.path],
      data: { title: p.description },
    }));
  const coreRoutes: Routes = corePages.map((page) => ({
    path: page.path,
    loadComponent: page.loadComponent,
    canDeactivate: [unsavedChangesGuard],
    data: { title: page.title },
  }));

  return [
    { path: '', redirectTo: defaultPath, pathMatch: 'full' },
    ...pluginRoutes,
    ...coreRoutes,
    { path: '**', redirectTo: defaultPath },
  ];
}
