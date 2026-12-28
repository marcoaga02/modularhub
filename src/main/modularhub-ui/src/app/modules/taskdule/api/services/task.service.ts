import { inject, Injectable } from '@angular/core';
import { UUID } from 'app/core/api/models/uuid';
import { TaskApiService, TaskCreateRequest } from 'app/modules/taskdule/api/generated';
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
}
