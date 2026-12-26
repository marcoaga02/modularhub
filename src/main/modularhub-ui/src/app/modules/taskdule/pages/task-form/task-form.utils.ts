import { TaskCreateRequest, TaskPriority } from 'app/modules/taskdule/api/generated';

export interface TaskFormValue {
  name: string;
  description: string;
  priority: TaskPriority;
}

export function toTaskCreateRequest(value: TaskFormValue): TaskCreateRequest {
  return {
    name: value.name.trim(),
    description: value.description.trim() || undefined,
    priority: value.priority,
  };
}
