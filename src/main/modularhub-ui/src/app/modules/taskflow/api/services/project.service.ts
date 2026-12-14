import { inject, Injectable } from '@angular/core';
import { UUID } from 'app/core/api/models/uuid';
import {
  ProjectApiService,
  ProjectCreateRequest,
  ProjectUpdateRequest,
} from 'app/modules/taskflow/api/generated';
import { ProjectCriteria } from 'app/modules/taskflow/api/project-criteria';

@Injectable({
  providedIn: 'root',
})
export class ProjectService {
  private readonly projectApi = inject(ProjectApiService);

  /** Returns the full HTTP response: the total count is in the pagination headers. */
  getProjects(criteria: ProjectCriteria) {
    return this.projectApi.getAllProjects(
      criteria.filter.text,
      criteria.page,
      criteria.size,
      criteria.sort ? [criteria.sort] : undefined,
      'response',
    );
  }

  createProject(project: ProjectCreateRequest) {
    return this.projectApi.createProject(project);
  }

  updateProject(id: UUID, project: ProjectUpdateRequest) {
    return this.projectApi.updateProject(id, project);
  }

  deleteProject(id: UUID) {
    return this.projectApi.deleteProjectByUuid(id);
  }
}
