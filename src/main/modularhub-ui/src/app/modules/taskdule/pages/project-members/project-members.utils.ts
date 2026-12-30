import { ProjectMemberResponse } from 'app/modules/taskdule/api/generated';

/** Whether the member is the only admin among the members. */
export function isOnlyAdmin(
  member: ProjectMemberResponse,
  members: ProjectMemberResponse[],
): boolean {
  return member.role.admin && members.filter(({ role }) => role.admin).length === 1;
}
