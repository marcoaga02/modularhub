import { UUID } from 'app/core/api/models/uuid';
import {
  ProjectMemberResponse,
  ProjectResponse,
  ProjectRoleSummary,
} from 'app/modules/taskdule/api/generated';
import {
  canManageMember,
  isOnlyAdmin,
} from 'app/modules/taskdule/pages/project-members/project-members.utils';
import {
  ADMIN_ROLE,
  MEMBER_ROLE,
  SYSTEM_ROLE,
} from 'app/modules/taskdule/utils/testing/project-role.fixtures';

const anna = memberWith('anna', ADMIN_ROLE);
const bruno = memberWith('bruno', MEMBER_ROLE);
const carla = memberWith('carla', ADMIN_ROLE);

function memberWith(username: string, role: ProjectRoleSummary): ProjectMemberResponse {
  return { userId: username as UUID, firstname: username, lastname: 'Rossi', username, role };
}

describe('canManageMember', () => {
  function projectWith(role: ProjectRoleSummary): ProjectResponse {
    return { id: 'project-id' as UUID, name: 'ModularHub', code: 'MH', role, permissions: [] };
  }

  it('should allow an admin to manage every member', () => {
    expect(canManageMember(anna, projectWith(ADMIN_ROLE))).toBe(true);
    expect(canManageMember(bruno, projectWith(ADMIN_ROLE))).toBe(true);
  });

  it('should allow the others to manage only who is not an admin', () => {
    expect(canManageMember(anna, projectWith(MEMBER_ROLE))).toBe(false);
    expect(canManageMember(bruno, projectWith(MEMBER_ROLE))).toBe(true);
  });

  it('should not treat the other system roles as admin', () => {
    const dario = memberWith('dario', SYSTEM_ROLE);

    expect(canManageMember(dario, projectWith(MEMBER_ROLE))).toBe(true);
    expect(canManageMember(anna, projectWith(SYSTEM_ROLE))).toBe(false);
  });
});

describe('isOnlyAdmin', () => {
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
