import { PermissionGroup, RoleResponse } from 'app/core/api/generated';
import { getRoleName, RoleItem } from 'app/core/utils/functions/role-name.utils';

export interface RoleGroup {
  namespace: string;
  icon: string;
  roles: RoleItem[];
}

export function groupRolesByScope(
  catalog: PermissionGroup[],
  roles: RoleResponse[],
  language: string,
): RoleGroup[] {
  const items = roles
    .map((role): RoleItem => ({ ...role, label: getRoleName(role, language) }))
    .sort(
      (a, b) => Number(b.system) - Number(a.system) || a.label.localeCompare(b.label, language),
    );

  return catalog
    .map((group) => ({
      namespace: group.namespace,
      icon: group.icon,
      roles: items.filter((role) => role.namespace === group.namespace),
    }))
    .filter((group) => group.roles.length > 0);
}

export function upsertRole(roles: RoleResponse[], saved: RoleResponse): RoleResponse[] {
  return roles.some((role) => role.id === saved.id)
    ? roles.map((role) => (role.id === saved.id ? saved : role))
    : [...roles, saved];
}
