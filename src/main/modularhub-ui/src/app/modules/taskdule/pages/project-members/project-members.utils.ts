import { ProjectMemberResponse, ProjectRole } from 'app/modules/taskdule/api/generated';

/** Whether the member is the only admin among the members. */
export function isOnlyAdmin(
  member: ProjectMemberResponse,
  members: ProjectMemberResponse[],
): boolean {
  return (
    member.role === ProjectRole.Admin &&
    members.filter(({ role }) => role === ProjectRole.Admin).length === 1
  );
}
