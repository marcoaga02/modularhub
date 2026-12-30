import { HttpErrorResponse } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import {
  ActivatedRouteSnapshot,
  convertToParamMap,
  RedirectCommand,
  RouterStateSnapshot,
} from '@angular/router';
import { firstValueFrom, Observable, of, throwError } from 'rxjs';
import { UUID } from 'app/core/api/models/uuid';
import { ProjectResponse } from 'app/modules/taskdule/api/generated';
import { ProjectService } from 'app/modules/taskdule/api/services/project.service';
import { projectResolver } from 'app/modules/taskdule/routing/project.resolver';
import {
  MEMBER_PERMISSIONS,
  MEMBER_ROLE,
} from 'app/modules/taskdule/utils/testing/project-role.fixtures';

describe('projectResolver', () => {
  const projectId = 'project-id' as UUID;
  const project: ProjectResponse = {
    id: projectId,
    name: 'ModularHub',
    code: 'MH',
    role: MEMBER_ROLE,
    permissions: MEMBER_PERMISSIONS,
  };

  let projectService: { getProject: ReturnType<typeof vi.fn> };

  beforeEach(() => {
    projectService = { getProject: vi.fn() };
    TestBed.configureTestingModule({
      providers: [{ provide: ProjectService, useValue: projectService }],
    });
  });

  function resolve() {
    const route = {
      paramMap: convertToParamMap({ projectUuid: projectId }),
    } as ActivatedRouteSnapshot;
    return firstValueFrom(
      TestBed.runInInjectionContext(
        () => projectResolver(route, {} as RouterStateSnapshot) as Observable<unknown>,
      ),
    );
  }

  it('should resolve the project of the route', async () => {
    projectService.getProject.mockReturnValue(of(project));

    expect(await resolve()).toBe(project);
    expect(projectService.getProject).toHaveBeenCalledWith(projectId);
  });

  it('should redirect to the project list when the project cannot be loaded', async () => {
    projectService.getProject.mockReturnValue(
      throwError(() => new HttpErrorResponse({ status: 404 })),
    );

    const result = await resolve();

    expect(result).toBeInstanceOf(RedirectCommand);
    expect((result as RedirectCommand).redirectTo.toString()).toBe('/taskdule');
  });
});
