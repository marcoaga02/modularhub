import { TestBed } from '@angular/core/testing';
import { ActivatedRouteSnapshot, RedirectCommand, RouterStateSnapshot } from '@angular/router';
import { UUID } from 'app/core/api/models/uuid';
import { ProjectResponse, ProjectRole } from 'app/modules/taskdule/api/generated';
import { adminProjectResolver } from 'app/modules/taskdule/routing/admin-project.resolver';

describe('adminProjectResolver', () => {
  function projectWith(role: ProjectRole): ProjectResponse {
    return { id: 'project-id' as UUID, name: 'ModularHub', code: 'MH', role };
  }

  function resolve(project: ProjectResponse) {
    const route = { parent: { data: { project } } } as unknown as ActivatedRouteSnapshot;
    return TestBed.runInInjectionContext(() =>
      adminProjectResolver(route, {} as RouterStateSnapshot),
    );
  }

  it('should resolve the project of the parent route for an admin', () => {
    const project = projectWith(ProjectRole.Admin);

    expect(resolve(project)).toBe(project);
  });

  it('should redirect a member to the tasks of the project', () => {
    const result = resolve(projectWith(ProjectRole.Member));

    expect(result).toBeInstanceOf(RedirectCommand);
    expect((result as RedirectCommand).redirectTo.toString()).toBe(
      '/taskdule/projects/project-id/tasks',
    );
  });
});
