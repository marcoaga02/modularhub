import { ProjectPermission } from 'app/modules/taskdule/api/generated';
import {
  toProjectRoleFormValue,
  toProjectRoleRequest,
} from 'app/modules/taskdule/pages/project-role-detail/project-role-detail.utils';
import { MEMBER_ROLE_RESPONSE } from 'app/modules/taskdule/utils/testing/project-role.fixtures';

describe('project role detail utils', () => {
  const translations = {
    en: { name: 'Member', description: 'Works on the tasks' },
    it: { name: 'Membro', description: 'Lavora sui task' },
  };

  it('should map the role to the form value', () => {
    expect(toProjectRoleFormValue(MEMBER_ROLE_RESPONSE)).toEqual({
      translations,
      permissions: [ProjectPermission.TaskCreate, ProjectPermission.TaskUpdate],
    });
  });

  it('should map the form value to the request', () => {
    const permissions = [ProjectPermission.MemberManage, ProjectPermission.TaskCreate];

    expect(toProjectRoleRequest({ translations, permissions })).toEqual({
      translations: MEMBER_ROLE_RESPONSE.translations,
      permissions: [ProjectPermission.TaskCreate, ProjectPermission.MemberManage],
    });
  });
});
