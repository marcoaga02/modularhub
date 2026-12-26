import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { firstValueFrom } from 'rxjs';

import { UUID } from 'app/core/api/models/uuid';
import {
  provideApi,
  WorkflowResponse,
  WorkflowStateRequest,
  WorkflowStateResponse,
  WorkflowTransition,
} from 'app/modules/taskdule/api/generated';
import { WorkflowService } from 'app/modules/taskdule/api/services/workflow.service';

describe('WorkflowService', () => {
  const apiUrl = 'http://test/api';
  const projectId = 'project-id' as UUID;
  const todoId = 'todo-id' as UUID;
  const doneId = 'done-id' as UUID;
  const workflowUrl = `${apiUrl}/taskdule/projects/${projectId}/workflow`;
  const request: WorkflowStateRequest = { name: 'To do', initialState: true, finalState: false };
  const state: WorkflowStateResponse = { id: todoId, ...request, taskCount: 0 };
  const transition: WorkflowTransition = { from: todoId, to: doneId };

  let service: WorkflowService;
  let httpTesting: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting(), provideApi(apiUrl)],
    });
    service = TestBed.inject(WorkflowService);
    httpTesting = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpTesting.verify();
  });

  it('should get the workflow of a project', async () => {
    const workflow: WorkflowResponse = { states: [state], transitions: [transition] };

    const result = firstValueFrom(service.getWorkflow(projectId));

    const call = httpTesting.expectOne(workflowUrl);
    expect(call.request.method).toBe('GET');
    call.flush(workflow);

    expect(await result).toEqual(workflow);
  });

  it('should create a state', async () => {
    const result = firstValueFrom(service.createState(projectId, request));

    const call = httpTesting.expectOne(`${workflowUrl}/states`);
    expect(call.request.method).toBe('POST');
    expect(call.request.body).toEqual(request);
    call.flush(state);

    expect(await result).toEqual(state);
  });

  it('should update a state', async () => {
    const result = firstValueFrom(service.updateState(projectId, todoId, request));

    const call = httpTesting.expectOne(`${workflowUrl}/states/${todoId}`);
    expect(call.request.method).toBe('PUT');
    expect(call.request.body).toEqual(request);
    call.flush(state);

    expect(await result).toEqual(state);
  });

  it('should delete a state', async () => {
    const result = firstValueFrom(service.deleteState(projectId, todoId));

    const call = httpTesting.expectOne(`${workflowUrl}/states/${todoId}`);
    expect(call.request.method).toBe('DELETE');
    call.flush(null);

    await result;
  });

  it('should delete a state moving its tasks to the target state', async () => {
    const result = firstValueFrom(service.deleteState(projectId, todoId, doneId));

    const call = httpTesting.expectOne(`${workflowUrl}/states/${todoId}?targetStateUuid=${doneId}`);
    expect(call.request.method).toBe('DELETE');
    call.flush(null);

    await result;
  });

  it('should send the states in their new order', async () => {
    const result = firstValueFrom(service.reorderStates(projectId, [doneId, todoId]));

    const call = httpTesting.expectOne(`${workflowUrl}/states/order`);
    expect(call.request.method).toBe('PUT');
    expect(call.request.body).toEqual({ stateIds: [doneId, todoId] });
    call.flush(null);

    await result;
  });

  it('should send all the transitions of the workflow', async () => {
    const result = firstValueFrom(service.updateTransitions(projectId, [transition]));

    const call = httpTesting.expectOne(`${workflowUrl}/transitions`);
    expect(call.request.method).toBe('PUT');
    expect(call.request.body).toEqual({ transitions: [transition] });
    call.flush(null);

    await result;
  });
});
