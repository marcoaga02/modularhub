import { inject } from '@angular/core';
import { RedirectCommand, ResolveFn, Router } from '@angular/router';
import { catchError, of } from 'rxjs';
import { UUID } from 'app/core/api/models/uuid';
import { ProjectResponse, TaskDetailResponse } from 'app/modules/taskdule/api/generated';
import { TaskService } from 'app/modules/taskdule/api/services/task.service';
import { projectTasksUrl } from 'app/modules/taskdule/routing/urls';

export const taskResolver: ResolveFn<TaskDetailResponse> = (route) => {
  const router = inject(Router);
  const project: ProjectResponse = route.parent!.data['project'];

  return inject(TaskService)
    .getTask(project.id, route.paramMap.get('taskUuid') as UUID)
    .pipe(
      catchError(() => of(new RedirectCommand(router.createUrlTree(projectTasksUrl(project.id))))),
    );
};
