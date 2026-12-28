import { UUID } from 'app/core/api/models/uuid';
import { TaskPriority } from 'app/modules/taskdule/api/generated';

export interface TaskCriteria {
  stateIds: UUID[];
  priorities: TaskPriority[];
  text: string;
  assigneeIds: UUID[];
  unassigned: boolean;
}

export const NO_TASK_CRITERIA: TaskCriteria = {
  stateIds: [],
  priorities: [],
  text: '',
  assigneeIds: [],
  unassigned: false,
};
