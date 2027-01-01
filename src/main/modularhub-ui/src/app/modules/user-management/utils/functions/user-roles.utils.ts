import { RoleSummary } from 'app/core/api/generated';
import { toRoleItems } from 'app/core/utils/functions/role-name.utils';

/** Roles of a user with their name as label: the administrator first, then as in `toRoleItems`. */
export function toUserRoleItems(
  roles: RoleSummary[],
  language: string,
): (RoleSummary & { label: string })[] {
  return toRoleItems(roles, language).sort((a, b) => Number(b.admin) - Number(a.admin));
}
