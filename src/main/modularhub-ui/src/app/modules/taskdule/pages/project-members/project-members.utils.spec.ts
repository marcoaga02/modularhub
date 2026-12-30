import { UUID } from 'app/core/api/models/uuid';
import { ProjectMemberResponse, ProjectRoleSummary } from 'app/modules/taskdule/api/generated';
import { isOnlyAdmin } from 'app/modules/taskdule/pages/project-members/project-members.utils';
import {
  ADMIN_ROLE,
  MEMBER_ROLE,
  SYSTEM_ROLE,
} from 'app/modules/taskdule/utils/testing/project-role.fixtures';

describe('isOnlyAdmin', () => {
  const anna = memberWith('anna', ADMIN_ROLE);
  const bruno = memberWith('bruno', MEMBER_ROLE);
  const carla = memberWith('carla', ADMIN_ROLE);

  function memberWith(username: string, role: ProjectRoleSummary): ProjectMemberResponse {
    return { userId: username as UUID, firstname: username, lastname: 'Rossi', username, role };
  }

  it('should be true only for the admin when there is one', () => {
    expect(isOnlyAdmin(anna, [anna, bruno])).toBe(true);
    expect(isOnlyAdmin(bruno, [anna, bruno])).toBe(false);
  });

  it('should be false when there is another admin', () => {
    expect(isOnlyAdmin(anna, [anna, bruno, carla])).toBe(false);
  });

  it('should not count the other system roles as admin', () => {
    const dario = memberWith('dario', SYSTEM_ROLE);

    expect(isOnlyAdmin(anna, [anna, dario])).toBe(true);
    expect(isOnlyAdmin(dario, [bruno, dario])).toBe(false);
  });
});
