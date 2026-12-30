import { Language } from 'app/core/api/generated';
import { UUID } from 'app/core/api/models/uuid';
import {
  ProjectPermission,
  ProjectRoleResponse,
  ProjectRoleSummary,
} from 'app/modules/taskdule/api/generated';

export const ADMIN_PERMISSIONS = Object.values(ProjectPermission);
export const MEMBER_PERMISSIONS = [ProjectPermission.TaskCreate, ProjectPermission.TaskUpdate];

export const ADMIN_ROLE: ProjectRoleSummary = {
  id: 'admin-role-id' as UUID,
  admin: true,
  system: true,
  translations: [
    { language: Language.En, name: 'Administrator', description: 'Every permission' },
    { language: Language.It, name: 'Amministratore', description: 'Tutti i permessi' },
  ],
};

export const MEMBER_ROLE: ProjectRoleSummary = {
  id: 'member-role-id' as UUID,
  admin: false,
  system: false,
  translations: [
    { language: Language.En, name: 'Member', description: 'Works on the tasks' },
    { language: Language.It, name: 'Membro', description: 'Lavora sui task' },
  ],
};

export const SYSTEM_ROLE: ProjectRoleSummary = {
  id: 'system-role-id' as UUID,
  admin: false,
  system: true,
  translations: [
    { language: Language.En, name: 'Auditor', description: 'Views the project' },
    { language: Language.It, name: 'Revisore', description: 'Consulta il progetto' },
  ],
};

export const ADMIN_ROLE_RESPONSE: ProjectRoleResponse = {
  ...ADMIN_ROLE,
  permissions: ADMIN_PERMISSIONS,
  memberCount: 1,
};

export const MEMBER_ROLE_RESPONSE: ProjectRoleResponse = {
  ...MEMBER_ROLE,
  permissions: MEMBER_PERMISSIONS,
  memberCount: 0,
};
