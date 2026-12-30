import { inject, Injectable } from '@angular/core';
import { UUID } from 'app/core/api/models/uuid';
import { ProjectRoleApiService, ProjectRoleRequest } from 'app/modules/taskdule/api/generated';

@Injectable({
  providedIn: 'root',
})
export class ProjectRoleService {
  private readonly projectRoleApi = inject(ProjectRoleApiService);

  getRoles() {
    return this.projectRoleApi.getAllProjectRoles();
  }

  createRole(role: ProjectRoleRequest) {
    return this.projectRoleApi.createProjectRole(role);
  }

  updateRole(id: UUID, role: ProjectRoleRequest) {
    return this.projectRoleApi.updateProjectRole(id, role);
  }

  deleteRole(id: UUID) {
    return this.projectRoleApi.deleteProjectRole(id);
  }
}
