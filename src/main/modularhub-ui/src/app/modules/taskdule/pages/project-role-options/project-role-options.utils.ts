import { getTranslation } from 'app/core/utils/functions/language.utils';
import { toRoleItems } from 'app/core/utils/functions/role-name.utils';
import { UUID } from 'app/core/api/models/uuid';
import { ProjectRoleSummary } from 'app/modules/taskdule/api/generated';

export interface ProjectRoleOption {
  value: UUID;
  label: string;
  description: string;
}

/** Options with the texts of the roles in the given language, the admin role first and only if it can be assigned. */
export function toRoleOptions(
  roles: ProjectRoleSummary[],
  language: string,
  canAssignAdmin: boolean,
): ProjectRoleOption[] {
  const assignable = roles.filter((role) => canAssignAdmin || !role.admin);

  return toRoleItems(assignable, language).map(({ id, label, translations }) => ({
    value: id,
    label,
    description: getTranslation(translations, language)?.description ?? '',
  }));
}
