import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { firstValueFrom } from 'rxjs';

import { UUID } from 'app/core/api/models/uuid';
import {
  provideApi,
  TaskCreateRequest,
  TaskPriority,
  TaskResponse,
} from 'app/modules/taskdule/api/generated';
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
    const result = firstValueFrom(service.getTasks(projectId));

    const call = httpTesting.expectOne(tasksUrl);
    expect(call.request.method).toBe('GET');
    call.flush([task]);

    expect(await result).toEqual([task]);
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
