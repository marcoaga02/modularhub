import { inject, Injectable } from '@angular/core';
import { UUID } from 'app/core/api/models/uuid';
import {
  TaskApiService,
  TaskCreateRequest,
  TaskPriority,
} from 'app/modules/taskdule/api/generated';
import { TaskCriteria } from 'app/modules/taskdule/api/task-criteria';

@Injectable({
  providedIn: 'root',
})
export class TaskService {
  private readonly taskApi = inject(TaskApiService);

  getTasks(projectId: UUID, { stateIds, priorities, text, assigneeIds, unassigned }: TaskCriteria) {
    return this.taskApi.getProjectTasks(
      projectId,
      stateIds,
      priorities,
      text,
      assigneeIds,
      unassigned,
    );
  }

  createTask(projectId: UUID, task: TaskCreateRequest) {
    return this.taskApi.createTask(projectId, task);
  }

  getTask(projectId: UUID, taskId: UUID) {
    return this.taskApi.getTask(projectId, taskId);
  }

  updateName(projectId: UUID, taskId: UUID, name: string) {
    return this.taskApi.updateTaskName(projectId, taskId, { name });
  }

  updateDescription(projectId: UUID, taskId: UUID, description?: string) {
    return this.taskApi.updateTaskDescription(projectId, taskId, { description });
  }

  updatePriority(projectId: UUID, taskId: UUID, priority: TaskPriority) {
    return this.taskApi.updateTaskPriority(projectId, taskId, { priority });
  }

  updateState(projectId: UUID, taskId: UUID, stateId: UUID) {
    return this.taskApi.updateTaskState(projectId, taskId, { stateId });
  }

  updateAssignee(projectId: UUID, taskId: UUID, assigneeId?: UUID) {
    return this.taskApi.updateTaskAssignee(projectId, taskId, { assigneeId });
  }

  updatePosition(projectId: UUID, taskId: UUID, afterTaskId?: UUID) {
    return this.taskApi.updateTaskPosition(projectId, taskId, { afterTaskId });
  }

  deleteTask(projectId: UUID, taskId: UUID) {
    return this.taskApi.deleteTask(projectId, taskId);
  }
}
