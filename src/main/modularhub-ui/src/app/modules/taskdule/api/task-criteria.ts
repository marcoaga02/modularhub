import { UUID } from 'app/core/api/models/uuid';
import { TaskPriority } from 'app/modules/taskdule/api/generated';

export interface TaskCriteria {
  stateIds: UUID[];
  priorities: TaskPriority[];
  text: string;
}

export const NO_TASK_CRITERIA: TaskCriteria = { stateIds: [], priorities: [], text: '' };
