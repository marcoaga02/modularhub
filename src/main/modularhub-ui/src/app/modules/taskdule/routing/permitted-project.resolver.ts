import { inject } from '@angular/core';
import { RedirectCommand, ResolveFn, Router } from '@angular/router';
import { UUID } from 'app/core/api/models/uuid';
import { ProjectPermission, ProjectResponse } from 'app/modules/taskdule/api/generated';

/** Project of the parent route, only with the permission in it; without, to the fallback page. */
export function permittedProjectResolver(
  permission: ProjectPermission,
  fallbackUrl: (projectId: UUID) => string[],
): ResolveFn<ProjectResponse> {
  return (route) => {
    const project: ProjectResponse = route.parent!.data['project'];

    return project.permissions.includes(permission)
      ? project
      : new RedirectCommand(inject(Router).createUrlTree(fallbackUrl(project.id)));
  };
}
