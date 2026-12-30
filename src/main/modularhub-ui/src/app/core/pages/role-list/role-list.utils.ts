import { PermissionGroup, RoleResponse } from 'app/core/api/generated';
import { RoleItem, toRoleItems } from 'app/core/utils/functions/role-name.utils';

export interface RoleGroup {
  namespace: string;
  icon: string;
  roles: RoleItem[];
}

/**
 * Groups the roles by scope in catalog order, leaving out empty scopes. Within a scope system roles
 * come first, then the others by name.
 */
export function groupRolesByScope(
  catalog: PermissionGroup[],
  roles: RoleResponse[],
  language: string,
): RoleGroup[] {
  const items = toRoleItems(roles, language);

  return catalog
    .map((group) => ({
      namespace: group.namespace,
      icon: group.icon,
      roles: items.filter((role) => role.namespace === group.namespace),
    }))
    .filter((group) => group.roles.length > 0);
}
