import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { firstValueFrom } from 'rxjs';

import { HttpHeader } from 'app/core/api/http-header';
import { UUID } from 'app/core/api/models/uuid';
import {
  ProjectCreateRequest,
  ProjectResponse,
  ProjectSortField,
  ProjectUpdateRequest,
  provideApi,
} from 'app/modules/taskdule/api/generated';
import { ProjectService } from 'app/modules/taskdule/api/services/project.service';
import { ProjectCriteria } from 'app/modules/taskdule/api/project-criteria';
import {
  ADMIN_PERMISSIONS,
  ADMIN_ROLE,
} from 'app/modules/taskdule/utils/testing/project-role.fixtures';

describe('ProjectService', () => {
  const apiUrl = 'http://test/api';
  const projectId = 'project-id' as UUID;
  const project: ProjectResponse = {
    id: projectId,
    name: 'ModularHub',
    description: 'Modular platform',
    code: 'MH',
    role: ADMIN_ROLE,
    permissions: ADMIN_PERMISSIONS,
  };

  let service: ProjectService;
  let httpTesting: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting(), provideApi(apiUrl)],
    });
    service = TestBed.inject(ProjectService);
    httpTesting = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpTesting.verify();
  });

  it('should send criteria as query params and return the full response', async () => {
    const criteria = new ProjectCriteria(40, 20, { text: 'modular' }, ProjectSortField.Code);

    const result = firstValueFrom(service.getProjects(criteria));

    const request = httpTesting.expectOne((r) => r.url === `${apiUrl}/taskdule/projects`);
    expect(request.request.method).toBe('GET');
    expect(request.request.params.get('text')).toBe('modular');
    expect(request.request.params.get('page')).toBe('2');
    expect(request.request.params.get('size')).toBe('20');
    expect(request.request.params.get('sort')).toBe('code');
    request.flush([project], { headers: { [HttpHeader.TotalCount]: '1' } });

    const response = await result;
    expect(response.body).toEqual([project]);
    expect(response.headers.get(HttpHeader.TotalCount)).toBe('1');
  });

  it('should get the page of the joinable projects matching the criteria', async () => {
    const joinable = { id: projectId, name: 'ModularHub', code: 'MH' };
    const criteria = new ProjectCriteria(40, 20, { text: 'modular' }, ProjectSortField.Code);

    const result = firstValueFrom(service.getJoinableProjects(criteria));

    const request = httpTesting.expectOne((r) => r.url === `${apiUrl}/taskdule/joinable-projects`);
    expect(request.request.method).toBe('GET');
    expect(request.request.params.get('text')).toBe('modular');
    expect(request.request.params.get('page')).toBe('2');
    expect(request.request.params.get('size')).toBe('20');
    expect(request.request.params.get('sort')).toBe('code');
    request.flush([joinable], { headers: { [HttpHeader.TotalCount]: '1' } });

    const response = await result;
    expect(response.body).toEqual([joinable]);
    expect(response.headers.get(HttpHeader.TotalCount)).toBe('1');
  });

  it('should get a project', async () => {
    const result = firstValueFrom(service.getProject(projectId));

    const request = httpTesting.expectOne(`${apiUrl}/taskdule/projects/${projectId}`);
    expect(request.request.method).toBe('GET');
    request.flush(project);

    expect(await result).toEqual(project);
  });

  it('should create a project', async () => {
    const createRequest: ProjectCreateRequest = { name: 'ModularHub', code: 'MH' };

    const result = firstValueFrom(service.createProject(createRequest));

    const request = httpTesting.expectOne(`${apiUrl}/taskdule/projects`);
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual(createRequest);
    request.flush(project);

    expect(await result).toEqual(project);
  });

  it('should update a project', async () => {
    const updateRequest: ProjectUpdateRequest = { name: 'ModularHub', description: 'Platform' };

    const result = firstValueFrom(service.updateProject(projectId, updateRequest));

    const request = httpTesting.expectOne(`${apiUrl}/taskdule/projects/${projectId}`);
    expect(request.request.method).toBe('PUT');
    expect(request.request.body).toEqual(updateRequest);
    request.flush(project);

    expect(await result).toEqual(project);
  });

  it('should delete a project', async () => {
    const result = firstValueFrom(service.deleteProject(projectId));

    const request = httpTesting.expectOne(`${apiUrl}/taskdule/projects/${projectId}`);
    expect(request.request.method).toBe('DELETE');
    request.flush(null);

    await result;
  });
});
