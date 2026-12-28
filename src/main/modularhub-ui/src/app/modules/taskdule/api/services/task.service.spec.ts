import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { firstValueFrom } from 'rxjs';

import { UUID } from 'app/core/api/models/uuid';
import {
  provideApi,
  TaskCreateRequest,
  TaskListResponse,
  TaskPriority,
  TaskResponse,
} from 'app/modules/taskdule/api/generated';
import { NO_TASK_CRITERIA, TaskCriteria } from 'app/modules/taskdule/api/task-criteria';
import { TaskService } from 'app/modules/taskdule/api/services/task.service';

describe('TaskService', () => {
  const apiUrl = 'http://test/api';
  const projectId = 'project-id' as UUID;
  const tasksUrl = `${apiUrl}/taskdule/projects/${projectId}/tasks`;
  const request: TaskCreateRequest = { name: 'Login page', priority: TaskPriority.High };
  const task: TaskResponse = {
    id: 'task-id' as UUID,
    key: 'ALPHA-1',
    name: 'Login page',
    priority: TaskPriority.High,
    state: { id: 'todo-id' as UUID, name: 'To do' },
  };
  const response: TaskListResponse = { total: 12, tasks: [task] };
  const criteria: TaskCriteria = {
    stateIds: ['todo-id' as UUID, 'done-id' as UUID],
    priorities: [TaskPriority.High, TaskPriority.Low],
    text: 'login',
    assigneeIds: ['mario-id' as UUID, 'luisa-id' as UUID],
    unassigned: true,
  };

  let service: TaskService;
  let httpTesting: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting(), provideApi(apiUrl)],
    });
    service = TestBed.inject(TaskService);
    httpTesting = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpTesting.verify();
  });

  it('should get the tasks of the project', async () => {
    const result = firstValueFrom(service.getTasks(projectId, NO_TASK_CRITERIA));

    const call = httpTesting.expectOne((r) => r.url === tasksUrl);
    expect(call.request.method).toBe('GET');
    expect(call.request.params.has('state')).toBe(false);
    expect(call.request.params.has('priority')).toBe(false);
    expect(call.request.params.has('assignee')).toBe(false);
    call.flush(response);

    expect(await result).toEqual(response);
  });

  it('should send the criteria as query params when getting the tasks', async () => {
    const result = firstValueFrom(service.getTasks(projectId, criteria));

    const call = httpTesting.expectOne((r) => r.url === tasksUrl);
    expect(call.request.params.toString()).toBe(
      'state=todo-id&state=done-id&priority=HIGH&priority=LOW&text=login&assignee=mario-id&assignee=luisa-id&unassigned=true',
    );
    call.flush(response);

    await result;
  });

  it('should create a task in the project', async () => {
    const result = firstValueFrom(service.createTask(projectId, request));

    const call = httpTesting.expectOne(tasksUrl);
    expect(call.request.method).toBe('POST');
    expect(call.request.body).toEqual(request);
    call.flush(task);

    expect(await result).toEqual(task);
  });
});
