import { UUID } from 'app/core/api/models/uuid';

export const PROJECT_LIST_URL = '/taskdule';

export function projectTasksUrl(projectId: UUID): string[] {
  return [PROJECT_LIST_URL, 'projects', projectId, 'tasks'];
}

export function projectMembersUrl(projectId: UUID): string[] {
  return [PROJECT_LIST_URL, 'projects', projectId, 'settings', 'members'];
}
