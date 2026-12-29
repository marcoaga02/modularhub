import { inject } from '@angular/core';
import { RedirectCommand, ResolveFn, Router } from '@angular/router';
import { catchError, of } from 'rxjs';
import { UUID } from 'app/core/api/models/uuid';
import { ProjectResponse } from 'app/modules/taskdule/api/generated';
import { ProjectService } from 'app/modules/taskdule/api/services/project.service';
import { PROJECT_LIST_URL } from 'app/modules/taskdule/routing/urls';

/** Project of the `projectUuid` route parameter; when it cannot be loaded, back to the project list. */
export const projectResolver: ResolveFn<ProjectResponse> = (route) => {
  const router = inject(Router);

  return inject(ProjectService)
    .getProject(route.paramMap.get('projectUuid') as UUID)
    .pipe(catchError(() => of(new RedirectCommand(router.parseUrl(PROJECT_LIST_URL)))));
};
