import { inject, Injectable } from '@angular/core';
import { UUID } from 'app/core/api/models/uuid';
import { TaskApiService, TaskCreateRequest } from 'app/modules/taskdule/api/generated';

@Injectable({
  providedIn: 'root',
})
export class TaskService {
  private readonly taskApi = inject(TaskApiService);

  getTasks(projectId: UUID) {
    return this.taskApi.getProjectTasks(projectId);
  }

  createTask(projectId: UUID, task: TaskCreateRequest) {
    return this.taskApi.createTask(projectId, task);
  }
}
