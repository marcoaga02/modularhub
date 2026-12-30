import { PermissionGroup } from 'app/core/api/generated';

export interface SelectionSummary {
  perGroup: Record<string, number>;
  selected: number;
  total: number;
}

/**
 * Counts the selected permissions per group and in total. Permissions outside the given groups are
 * not counted.
 */
export function summarizeSelection(
  groups: PermissionGroup[],
  permissions: string[],
): SelectionSummary {
  const selected = new Set(permissions);
  const perGroup = Object.fromEntries(
    groups.map((group) => [
      group.namespace,
      group.permissions.filter((permission) => selected.has(permission)).length,
    ]),
  );
  return {
    perGroup,
    selected: Object.values(perGroup).reduce((total, count) => total + count, 0),
    total: groups.reduce((total, group) => total + group.permissions.length, 0),
  };
}

/**
 * Selects every permission of the group, or deselects them all when they are already all selected.
 */
export function toggleGroup(permissions: string[], group: PermissionGroup): string[] {
  const others = permissions.filter((permission) => !group.permissions.includes(permission));
  const allSelected = group.permissions.every((permission) => permissions.includes(permission));
  return allSelected ? others : [...others, ...group.permissions];
}
