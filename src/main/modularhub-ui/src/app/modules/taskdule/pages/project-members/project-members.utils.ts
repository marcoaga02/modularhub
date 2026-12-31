import { ProjectMemberResponse, ProjectResponse } from 'app/modules/taskdule/api/generated';

/** Whether the current user can change the role of the member or remove them: admins are managed only by an admin. */
export function canManageMember(member: ProjectMemberResponse, project: ProjectResponse): boolean {
  return project.role.admin || !member.role.admin;
}

/** Whether the member is the only admin among the members. */
export function isOnlyAdmin(
  member: ProjectMemberResponse,
  members: ProjectMemberResponse[],
): boolean {
  return member.role.admin && members.filter(({ role }) => role.admin).length === 1;
}
