import { inject } from '@angular/core';
import { RedirectCommand, ResolveFn, Router } from '@angular/router';
import { ProjectResponse, ProjectRole } from 'app/modules/taskdule/api/generated';
import { projectTasksUrl } from 'app/modules/taskdule/routing/urls';

/** Project of the parent route, only for its admins; the other members go to its tasks. */
export const adminProjectResolver: ResolveFn<ProjectResponse> = (route) => {
  const project: ProjectResponse = route.parent!.data['project'];

  return project.role === ProjectRole.Admin
    ? project
    : new RedirectCommand(inject(Router).createUrlTree(projectTasksUrl(project.id)));
};
