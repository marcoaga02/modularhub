import { UUID } from 'app/core/api/models/uuid';
import { ProjectMemberResponse, ProjectRole } from 'app/modules/taskdule/api/generated';
import { isOnlyAdmin } from 'app/modules/taskdule/pages/project-members/project-members.utils';

describe('isOnlyAdmin', () => {
  const anna = memberWith('anna', ProjectRole.Admin);
  const bruno = memberWith('bruno', ProjectRole.Member);
  const carla = memberWith('carla', ProjectRole.Admin);

  function memberWith(username: string, role: ProjectRole): ProjectMemberResponse {
    return { userId: username as UUID, firstname: username, lastname: 'Rossi', username, role };
  }

  it('should be true only for the admin when there is one', () => {
    expect(isOnlyAdmin(anna, [anna, bruno])).toBe(true);
    expect(isOnlyAdmin(bruno, [anna, bruno])).toBe(false);
  });

  it('should be false when there is another admin', () => {
    expect(isOnlyAdmin(anna, [anna, bruno, carla])).toBe(false);
  });
});
