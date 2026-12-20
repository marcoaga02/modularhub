import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { firstValueFrom } from 'rxjs';

import { Language } from 'app/core/api/generated';
import { UUID } from 'app/core/api/models/uuid';
import {
  DefaultWorkflowResponse,
  DefaultWorkflowStateRequest,
  DefaultWorkflowStateResponse,
  provideApi,
  WorkflowTransition,
} from 'app/modules/taskdule/api/generated';
import { DefaultWorkflowService } from 'app/modules/taskdule/api/services/default-workflow.service';

describe('DefaultWorkflowService', () => {
  const apiUrl = 'http://test/api';
  const todoId = 'todo-id' as UUID;
  const doneId = 'done-id' as UUID;
  const workflowUrl = `${apiUrl}/taskdule/default-workflow`;
  const request: DefaultWorkflowStateRequest = {
    translations: [{ language: Language.En, name: 'To do' }],
    initialState: true,
    finalState: false,
  };
  const state: DefaultWorkflowStateResponse = { id: todoId, ...request };
  const transition: WorkflowTransition = { from: todoId, to: doneId };

  let service: DefaultWorkflowService;
  let httpTesting: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting(), provideApi(apiUrl)],
    });
    service = TestBed.inject(DefaultWorkflowService);
    httpTesting = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpTesting.verify();
  });

  it('should get the default workflow', async () => {
    const workflow: DefaultWorkflowResponse = { states: [state], transitions: [transition] };

    const result = firstValueFrom(service.getWorkflow());

    const call = httpTesting.expectOne(workflowUrl);
    expect(call.request.method).toBe('GET');
    call.flush(workflow);

    expect(await result).toEqual(workflow);
  });

  it('should create a state', async () => {
    const result = firstValueFrom(service.createState(request));

    const call = httpTesting.expectOne(`${workflowUrl}/states`);
    expect(call.request.method).toBe('POST');
    expect(call.request.body).toEqual(request);
    call.flush(state);

    expect(await result).toEqual(state);
  });

  it('should update a state', async () => {
    const result = firstValueFrom(service.updateState(todoId, request));

    const call = httpTesting.expectOne(`${workflowUrl}/states/${todoId}`);
    expect(call.request.method).toBe('PUT');
    expect(call.request.body).toEqual(request);
    call.flush(state);

    expect(await result).toEqual(state);
  });

  it('should delete a state', async () => {
    const result = firstValueFrom(service.deleteState(todoId));

    const call = httpTesting.expectOne(`${workflowUrl}/states/${todoId}`);
    expect(call.request.method).toBe('DELETE');
    call.flush(null);

    await result;
  });

  it('should send the states in their new order', async () => {
    const result = firstValueFrom(service.reorderStates([doneId, todoId]));

    const call = httpTesting.expectOne(`${workflowUrl}/states/order`);
    expect(call.request.method).toBe('PUT');
    expect(call.request.body).toEqual({ stateIds: [doneId, todoId] });
    call.flush(null);

    await result;
  });

  it('should send all the transitions of the workflow', async () => {
    const result = firstValueFrom(service.updateTransitions([transition]));

    const call = httpTesting.expectOne(`${workflowUrl}/transitions`);
    expect(call.request.method).toBe('PUT');
    expect(call.request.body).toEqual({ transitions: [transition] });
    call.flush(null);

    await result;
  });
});
