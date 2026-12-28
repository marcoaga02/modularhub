import { UUID } from 'app/core/api/models/uuid';
import { getFullName } from 'app/core/utils/functions/person-name.utils';
import {
  TaskAssigneeResponse,
  TaskCreateRequest,
  TaskPriority,
} from 'app/modules/taskdule/api/generated';
import { getSearchText } from 'app/modules/taskdule/utils/functions/people.utils';

export interface TaskFormValue {
  name: string;
  description: string;
  priority: TaskPriority;
  assigneeId: UUID | null;
}

export interface AssigneeOption {
  value: UUID | null;
  label: string;
  searchText: string;
  assignee?: TaskAssigneeResponse;
}

export function toTaskCreateRequest(value: TaskFormValue): TaskCreateRequest {
  return {
    name: value.name.trim(),
    description: value.description.trim() || undefined,
    priority: value.priority,
    assigneeId: value.assigneeId ?? undefined,
  };
}

/** Options to choose an assignee: nobody first, then the people in the given order. */
export function toAssigneeOptions(
  people: TaskAssigneeResponse[],
  unassignedLabel: string,
): AssigneeOption[] {
  return [
    { value: null, label: unassignedLabel, searchText: unassignedLabel },
    ...people.map((assignee) => ({
      value: assignee.userId,
      label: getFullName(assignee.firstname, assignee.lastname),
      searchText: getSearchText(assignee),
      assignee,
    })),
  ];
}
