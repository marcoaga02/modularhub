import { Language, PermissionGroup, RoleResponse, RoleUpdateRequest } from 'app/core/api/generated';
import { LANGUAGES } from 'app/core/utils/constants/languages';
import { ADMIN_ROLE_CODE } from 'app/core/utils/constants/roles';

export interface RoleTextValue {
  name: string;
  description: string;
}

export interface RoleFormValue {
  namespace: string;
  translations: Record<string, RoleTextValue>;
  permissions: string[];
}

export interface SelectionSummary {
  perGroup: Record<string, number>;
  selected: number;
  total: number;
}

export function visibleGroups(
  catalog: PermissionGroup[],
  role: Pick<RoleResponse, 'code'> | null,
  namespace: string,
): PermissionGroup[] {
  if (role?.code === ADMIN_ROLE_CODE) {
    return catalog;
  }
  return catalog.filter((group) => group.namespace === namespace);
}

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

export function toggleGroup(permissions: string[], group: PermissionGroup): string[] {
  const others = permissions.filter((permission) => !group.permissions.includes(permission));
  const allSelected = group.permissions.every((permission) => permissions.includes(permission));
  return allSelected ? others : [...others, ...group.permissions];
}

export function languagesCurrentFirst(languages: readonly Language[], current: string): Language[] {
  return [...languages].sort((a, b) => Number(b === current) - Number(a === current));
}

export function toRoleFormValue(role: RoleResponse): RoleFormValue {
  return {
    namespace: role.namespace,
    translations: Object.fromEntries(
      LANGUAGES.map((language) => {
        const translation = role.translations.find((t) => t.language === language);
        return [
          language,
          { name: translation?.name ?? '', description: translation?.description ?? '' },
        ];
      }),
    ),
    permissions: role.permissions,
  };
}

export function toRoleRequest(value: RoleFormValue): RoleUpdateRequest {
  return {
    translations: LANGUAGES.map((language) => ({ language, ...value.translations[language] })),
    permissions: value.permissions,
  };
}
