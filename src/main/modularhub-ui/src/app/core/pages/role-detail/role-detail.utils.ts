import { PermissionGroup, RoleResponse, RoleUpdateRequest } from 'app/core/api/generated';
import {
  RoleTextValue,
  toRoleTexts,
  toRoleTranslations,
} from 'app/core/components/role-texts/role-texts.utils';
import { ADMIN_ROLE_CODE } from 'app/core/utils/constants/roles';

export interface RoleFormValue {
  namespace: string;
  translations: Record<string, RoleTextValue>;
  permissions: string[];
}

/**
 * Permission groups shown for the role: ADMIN sees every group, any other role only the one of its
 * scope.
 */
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

/** Why the role cannot be deleted, or nothing when it can. */
export function deleteBlockedReason(role: Pick<RoleResponse, 'userCount'>): string | undefined {
  return role.userCount > 0 ? 'in-use' : undefined;
}

export function toRoleFormValue(role: RoleResponse): RoleFormValue {
  return {
    namespace: role.namespace,
    translations: toRoleTexts(role.translations),
    permissions: role.permissions,
  };
}

/** Request body without the scope, which can only be set when the role is created. */
export function toRoleRequest(value: RoleFormValue): RoleUpdateRequest {
  return {
    translations: toRoleTranslations(value.translations),
    permissions: value.permissions,
  };
}
