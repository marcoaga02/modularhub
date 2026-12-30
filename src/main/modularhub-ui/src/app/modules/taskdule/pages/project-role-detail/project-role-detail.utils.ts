import {
  RoleTextValue,
  toRoleTexts,
  toRoleTranslations,
} from 'app/core/components/role-texts/role-texts.utils';
import {
  ProjectPermission,
  ProjectRoleRequest,
  ProjectRoleResponse,
} from 'app/modules/taskdule/api/generated';

export type ProjectRoleItem = ProjectRoleResponse & { label: string };

export interface ProjectRoleFormValue {
  translations: Record<string, RoleTextValue>;
  permissions: string[];
}

export function toProjectRoleFormValue(role: ProjectRoleResponse): ProjectRoleFormValue {
  return { translations: toRoleTexts(role.translations), permissions: role.permissions };
}

export function toProjectRoleRequest(value: ProjectRoleFormValue): ProjectRoleRequest {
  return {
    translations: toRoleTranslations(value.translations),
    permissions: Object.values(ProjectPermission).filter((permission) =>
      value.permissions.includes(permission),
    ),
  };
}
