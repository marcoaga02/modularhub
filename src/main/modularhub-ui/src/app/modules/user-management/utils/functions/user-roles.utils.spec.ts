import { Language, RoleSummary } from 'app/core/api/generated';
import { UUID } from 'app/core/api/models/uuid';
import { toUserRoleItems } from 'app/modules/user-management/utils/functions/user-roles.utils';

describe('toUserRoleItems', () => {
  function role(name: string, flags: Partial<RoleSummary> = {}): RoleSummary {
    return {
      id: name as UUID,
      namespace: 'CORE',
      admin: false,
      system: false,
      translations: [{ language: Language.En, name, description: '' }],
      ...flags,
    };
  }

  it('should put the administrator first, then the system roles and the others by name', () => {
    const roles = [
      role('User viewer'),
      role('Project manager', { system: true }),
      role('Auditor'),
      role('Superuser', { system: true, admin: true }),
    ];

    expect(toUserRoleItems(roles, Language.En).map(({ label }) => label)).toEqual([
      'Superuser',
      'Project manager',
      'Auditor',
      'User viewer',
    ]);
  });
});
