import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { firstValueFrom } from 'rxjs';
import { UUID } from 'app/core/api/models/uuid';
import {
  ProjectMemberCandidateResponse,
  ProjectMemberCreateRequest,
  ProjectMemberResponse,
  ProjectRole,
  provideApi,
} from 'app/modules/taskdule/api/generated';
import { ProjectMemberService } from 'app/modules/taskdule/api/services/project-member.service';

describe('ProjectMemberService', () => {
  const apiUrl = 'http://test/api';
  const projectId = 'project-id' as UUID;
  const userId = 'user-id' as UUID;
  const membersUrl = `${apiUrl}/taskdule/projects/${projectId}/members`;
  const candidate: ProjectMemberCandidateResponse = {
    userId,
    firstname: 'Mario',
    lastname: 'Rossi',
    username: 'm.rossi',
  };
  const member: ProjectMemberResponse = { ...candidate, role: ProjectRole.Member };

  let service: ProjectMemberService;
  let httpTesting: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting(), provideApi(apiUrl)],
    });
    service = TestBed.inject(ProjectMemberService);
    httpTesting = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpTesting.verify();
  });

  it('should get the members of the project', async () => {
    const result = firstValueFrom(service.getMembers(projectId));

    httpTesting.expectOne({ method: 'GET', url: membersUrl }).flush([member]);

    expect(await result).toEqual([member]);
  });

  it('should get the candidates of the project', async () => {
    const result = firstValueFrom(service.getCandidates(projectId));

    httpTesting
      .expectOne({
        method: 'GET',
        url: `${apiUrl}/taskdule/projects/${projectId}/member-candidates`,
      })
      .flush([candidate]);

    expect(await result).toEqual([candidate]);
  });

  it('should add the members with their role', async () => {
    const request: ProjectMemberCreateRequest = { userIds: [userId], role: ProjectRole.Member };
    const result = firstValueFrom(service.addMembers(projectId, request));

    const call = httpTesting.expectOne({ method: 'POST', url: membersUrl });
    expect(call.request.body).toEqual(request);
    call.flush([member]);

    expect(await result).toEqual([member]);
  });

  it('should update the role of the member', async () => {
    const result = firstValueFrom(service.updateRole(projectId, userId, ProjectRole.Member));

    const call = httpTesting.expectOne({ method: 'PUT', url: `${membersUrl}/${userId}` });
    expect(call.request.body).toEqual({ role: ProjectRole.Member });
    call.flush(member);

    expect(await result).toEqual(member);
  });

  it('should remove the member', async () => {
    const result = firstValueFrom(service.removeMember(projectId, userId));

    httpTesting.expectOne({ method: 'DELETE', url: `${membersUrl}/${userId}` }).flush(null);

    expect(await result).toBeNull();
  });
});
