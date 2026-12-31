import { Language } from 'app/core/api/generated';
import { toRoleOptions } from 'app/modules/taskdule/pages/project-role-options/project-role-options.utils';
import { ADMIN_ROLE, MEMBER_ROLE } from 'app/modules/taskdule/utils/testing/project-role.fixtures';

describe('toRoleOptions', () => {
  it('should return the texts of the roles in the given language, the admin role first', () => {
    expect(toRoleOptions([MEMBER_ROLE, ADMIN_ROLE], Language.It, true)).toEqual([
      { value: ADMIN_ROLE.id, label: 'Amministratore', description: 'Tutti i permessi' },
      { value: MEMBER_ROLE.id, label: 'Membro', description: 'Lavora sui task' },
    ]);
  });

  it('should leave out the admin role when it cannot be assigned', () => {
    const options = toRoleOptions([MEMBER_ROLE, ADMIN_ROLE], Language.It, false);

    expect(options.map(({ value }) => value)).toEqual([MEMBER_ROLE.id]);
  });
});
