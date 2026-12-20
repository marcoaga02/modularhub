import { RoleSummary } from 'app/core/api/generated';
import { UUID } from 'app/core/api/models/uuid';
import { getTranslation } from 'app/core/utils/functions/language.utils';
import { compareRoles } from 'app/core/utils/functions/role-name.utils';

export type AssignableRole = RoleSummary & { label: string; description: string };

export interface AssignableRoleGroup {
  namespace: string;
  roles: AssignableRole[];
}

/**
 * Groups the roles by scope in order of first appearance. Within a scope system roles come first,
 * then the others by name.
 */
export function groupAssignableRoles(
  roles: RoleSummary[],
  language: string,
): AssignableRoleGroup[] {
  const groups = new Map<string, AssignableRole[]>();
  for (const role of roles) {
    const translation = getTranslation(role.translations, language);
    const item = {
      ...role,
      label: translation?.name ?? '',
      description: translation?.description ?? '',
    };
    groups.set(role.namespace, [...(groups.get(role.namespace) ?? []), item]);
  }

  return [...groups].map(([namespace, items]) => ({
    namespace,
    roles: items.sort(compareRoles(language)),
  }));
}

/** Roles added plus roles removed, whatever their order. */
export function countChanges(initial: UUID[], current: UUID[]): number {
  const added = current.filter((id) => !initial.includes(id));
  const removed = initial.filter((id) => !current.includes(id));
  return added.length + removed.length;
}

/** Roles of the group among the selected ones. */
export function countAssigned(group: AssignableRoleGroup, selected: UUID[]): number {
  return group.roles.filter((role) => selected.includes(role.id)).length;
}
