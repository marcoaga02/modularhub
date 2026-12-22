import { Plugin } from 'app/core/api/generated';
import { AppInfo } from 'app/core/routing/app-nav';
import { SETTINGS_APP, SETTINGS_PATH } from 'app/core/routing/core-pages';

/** App open at the given top level path: one of the plugins, the settings or none. */
export function findCurrentApp(path: string, plugins: Plugin[]): AppInfo | undefined {
  return path === SETTINGS_PATH ? SETTINGS_APP : plugins.find((plugin) => plugin.path === path);
}
