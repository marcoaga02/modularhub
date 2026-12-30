import { TestBed } from '@angular/core/testing';
import { ActivatedRouteSnapshot, RedirectCommand, RouterStateSnapshot } from '@angular/router';
import { UUID } from 'app/core/api/models/uuid';
import { ProjectPermission, ProjectResponse } from 'app/modules/taskdule/api/generated';
import { permittedProjectResolver } from 'app/modules/taskdule/routing/permitted-project.resolver';
import { projectTasksUrl } from 'app/modules/taskdule/routing/urls';
import { MEMBER_ROLE } from 'app/modules/taskdule/utils/testing/project-role.fixtures';

describe('permittedProjectResolver', () => {
  const resolver = permittedProjectResolver(ProjectPermission.MemberManage, projectTasksUrl);

  function projectWith(permissions: ProjectPermission[]): ProjectResponse {
    return {
      id: 'project-id' as UUID,
      name: 'ModularHub',
      code: 'MH',
      role: MEMBER_ROLE,
      permissions,
    };
  }

  function resolve(project: ProjectResponse) {
    const route = { parent: { data: { project } } } as unknown as ActivatedRouteSnapshot;
    return TestBed.runInInjectionContext(() => resolver(route, {} as RouterStateSnapshot));
  }

  it('should resolve the project of the parent route with the permission', () => {
    const project = projectWith([ProjectPermission.MemberManage]);

    expect(resolve(project)).toBe(project);
  });

  it('should redirect to the fallback page without the permission', () => {
    const result = resolve(projectWith([ProjectPermission.ProjectUpdate]));

    expect(result).toBeInstanceOf(RedirectCommand);
    expect((result as RedirectCommand).redirectTo.toString()).toBe(
      '/taskdule/projects/project-id/tasks',
    );
  });
});
