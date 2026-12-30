import { RoleResponse, RoleSummary } from 'app/core/api/generated';
import { getTranslation } from 'app/core/utils/functions/language.utils';

export type TranslatedRole = Pick<RoleSummary, 'translations'>;

export type RoleItem = RoleResponse & { label: string };

export type SortableRole = Pick<RoleItem, 'system' | 'label'>;

/** Role name with the same fallback as `getTranslation`, empty when the role has no translations. */
export function getRoleName(role: TranslatedRole, language: string): string {
  return getTranslation(role.translations, language)?.name ?? '';
}

/** Comparator that puts system roles first, then the others by label in the given language. */
export function compareRoles(language: string): (a: SortableRole, b: SortableRole) => number {
  return (a, b) => Number(b.system) - Number(a.system) || a.label.localeCompare(b.label, language);
}

/** Roles with their name in the given language as label, in the order of `compareRoles`. */
export function toRoleItems<T extends TranslatedRole & Pick<SortableRole, 'system'>>(
  roles: T[],
  language: string,
): (T & { label: string })[] {
  return roles
    .map((role) => ({ ...role, label: getRoleName(role, language) }))
    .sort(compareRoles(language));
}
