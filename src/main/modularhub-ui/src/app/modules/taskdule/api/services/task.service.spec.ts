import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { firstValueFrom } from 'rxjs';

import { UUID } from 'app/core/api/models/uuid';
import {
  provideApi,
  TaskCreateRequest,
  TaskDetailResponse,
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
  const taskUrl = `${tasksUrl}/${task.id}`;
  const detail: TaskDetailResponse = { ...task, createdOn: '2026-12-12T10:24:00Z' };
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

  it('should get a task of the project', async () => {
    const result = firstValueFrom(service.getTask(projectId, task.id));

    const call = httpTesting.expectOne(taskUrl);
    expect(call.request.method).toBe('GET');
    call.flush(detail);

    expect(await result).toEqual(detail);
  });

  it.each([
    {
      field: 'name',
      body: { name: 'Home' },
      update: () => service.updateName(projectId, task.id, 'Home'),
    },
    {
      field: 'description',
      body: { description: 'Text' },
      update: () => service.updateDescription(projectId, task.id, 'Text'),
    },
    {
      field: 'priority',
      body: { priority: TaskPriority.Low },
      update: () => service.updatePriority(projectId, task.id, TaskPriority.Low),
    },
    {
      field: 'state',
      body: { stateId: 'done-id' },
      update: () => service.updateState(projectId, task.id, 'done-id' as UUID),
    },
    {
      field: 'assignee',
      body: { assigneeId: 'mario-id' },
      update: () => service.updateAssignee(projectId, task.id, 'mario-id' as UUID),
    },
  ])('should update the $field of a task', async ({ field, body, update }) => {
    const result = firstValueFrom(update());

    const call = httpTesting.expectOne(`${taskUrl}/${field}`);
    expect(call.request.method).toBe('PUT');
    expect(call.request.body).toEqual(body);
    call.flush(detail);

    expect(await result).toEqual(detail);
  });

  it('should move a task after another one', async () => {
    const result = firstValueFrom(
      service.updatePosition(projectId, task.id, 'previous-id' as UUID),
    );

    const call = httpTesting.expectOne(`${taskUrl}/position`);
    expect(call.request.method).toBe('PUT');
    expect(call.request.body).toEqual({ afterTaskId: 'previous-id' });
    call.flush(null);

    await result;
  });

  it('should delete a task of the project', async () => {
    const result = firstValueFrom(service.deleteTask(projectId, task.id));

    const call = httpTesting.expectOne(taskUrl);
    expect(call.request.method).toBe('DELETE');
    call.flush(null);

    await result;
  });
});
