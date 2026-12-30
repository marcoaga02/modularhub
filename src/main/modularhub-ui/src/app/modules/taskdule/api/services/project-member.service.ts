import { inject, Injectable } from '@angular/core';
import { UUID } from 'app/core/api/models/uuid';
import {
  ProjectMemberApiService,
  ProjectMemberCreateRequest,
} from 'app/modules/taskdule/api/generated';

@Injectable({
  providedIn: 'root',
})
export class ProjectMemberService {
  private readonly projectMemberApi = inject(ProjectMemberApiService);

  getMembers(projectId: UUID) {
    return this.projectMemberApi.getProjectMembers(projectId);
  }

  getCandidates(projectId: UUID) {
    return this.projectMemberApi.getProjectMemberCandidates(projectId);
  }

  addMembers(projectId: UUID, members: ProjectMemberCreateRequest) {
    return this.projectMemberApi.addProjectMembers(projectId, members);
  }

  /** Makes the current user an admin of the project. */
  joinProject(projectId: UUID) {
    return this.projectMemberApi.joinProject(projectId);
  }

  updateRole(projectId: UUID, userId: UUID, roleId: UUID) {
    return this.projectMemberApi.updateProjectMember(projectId, userId, { roleId });
  }

  removeMember(projectId: UUID, userId: UUID) {
    return this.projectMemberApi.removeProjectMember(projectId, userId);
  }
}
