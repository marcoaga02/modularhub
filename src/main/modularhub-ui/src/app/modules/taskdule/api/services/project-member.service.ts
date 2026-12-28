import { inject, Injectable } from '@angular/core';
import { UUID } from 'app/core/api/models/uuid';
import {
  ProjectMemberApiService,
  ProjectMemberCreateRequest,
  ProjectRole,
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

  updateRole(projectId: UUID, userId: UUID, role: ProjectRole) {
    return this.projectMemberApi.updateProjectMember(projectId, userId, { role });
  }

  removeMember(projectId: UUID, userId: UUID) {
    return this.projectMemberApi.removeProjectMember(projectId, userId);
  }
}
