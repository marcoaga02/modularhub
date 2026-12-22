import { Plugin } from 'app/core/api/generated';
import { AppNavItem, RegisteredApp } from 'app/core/routing/app-nav';

/** Items without a permission, or whose permission the user has, in the declared order. */
export function authorizedNavItems<T extends AppNavItem>(
  items: T[],
  permissions: readonly string[],
): T[] {
  return items.filter((item) => !item.permission || permissions.includes(item.permission));
}

/** Plugins with routes in the registry, the only ones the user can open, in the received order. */
export function registeredPlugins(
  plugins: Plugin[],
  registry: Record<string, RegisteredApp>,
): Plugin[] {
  return plugins.filter((plugin) => registry[plugin.path]);
}
