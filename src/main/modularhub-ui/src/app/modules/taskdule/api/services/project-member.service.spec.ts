import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { firstValueFrom } from 'rxjs';
import { UUID } from 'app/core/api/models/uuid';
import {
  ProjectMemberCandidateResponse,
  ProjectMemberCreateRequest,
  ProjectMemberResponse,
  provideApi,
} from 'app/modules/taskdule/api/generated';
import { ProjectMemberService } from 'app/modules/taskdule/api/services/project-member.service';
import { MEMBER_ROLE } from 'app/modules/taskdule/utils/testing/project-role.fixtures';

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
  const member: ProjectMemberResponse = { ...candidate, role: MEMBER_ROLE };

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
    const request: ProjectMemberCreateRequest = { userIds: [userId], roleId: MEMBER_ROLE.id };
    const result = firstValueFrom(service.addMembers(projectId, request));

    const call = httpTesting.expectOne({ method: 'POST', url: membersUrl });
    expect(call.request.body).toEqual(request);
    call.flush([member]);

    expect(await result).toEqual([member]);
  });

  it('should join the project', async () => {
    const result = firstValueFrom(service.joinProject(projectId));

    httpTesting
      .expectOne({ method: 'POST', url: `${apiUrl}/taskdule/projects/${projectId}/join` })
      .flush(null);

    expect(await result).toBeNull();
  });

  it('should update the role of the member', async () => {
    const result = firstValueFrom(service.updateRole(projectId, userId, MEMBER_ROLE.id));

    const call = httpTesting.expectOne({ method: 'PUT', url: `${membersUrl}/${userId}` });
    expect(call.request.body).toEqual({ roleId: MEMBER_ROLE.id });
    call.flush(member);

    expect(await result).toEqual(member);
  });

  it('should remove the member', async () => {
    const result = firstValueFrom(service.removeMember(projectId, userId));

    httpTesting.expectOne({ method: 'DELETE', url: `${membersUrl}/${userId}` }).flush(null);

    expect(await result).toBeNull();
  });
});
