import { AppNavItem } from 'app/core/routing/app-nav';

/** Items without a permission, or whose permission the user has, in the declared order. */
export function authorizedNavItems<T extends AppNavItem>(
  items: T[],
  permissions: readonly string[],
): T[] {
  return items.filter((item) => !item.permission || permissions.includes(item.permission));
}
