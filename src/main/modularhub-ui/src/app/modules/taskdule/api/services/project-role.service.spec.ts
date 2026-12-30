import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { firstValueFrom } from 'rxjs';
import { ProjectRoleRequest, provideApi } from 'app/modules/taskdule/api/generated';
import { ProjectRoleService } from 'app/modules/taskdule/api/services/project-role.service';
import {
  ADMIN_ROLE_RESPONSE,
  MEMBER_ROLE_RESPONSE,
} from 'app/modules/taskdule/utils/testing/project-role.fixtures';

describe('ProjectRoleService', () => {
  const rolesUrl = 'http://test/api/taskdule/project-roles';
  const roleUrl = `${rolesUrl}/${MEMBER_ROLE_RESPONSE.id}`;
  const { translations, permissions } = MEMBER_ROLE_RESPONSE;
  const roleRequest: ProjectRoleRequest = { translations, permissions };

  let service: ProjectRoleService;
  let httpTesting: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting(), provideApi('http://test/api')],
    });
    service = TestBed.inject(ProjectRoleService);
    httpTesting = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpTesting.verify();
  });

  it('should get the roles', async () => {
    const roles = [ADMIN_ROLE_RESPONSE, MEMBER_ROLE_RESPONSE];
    const result = firstValueFrom(service.getRoles());

    httpTesting.expectOne({ method: 'GET', url: rolesUrl }).flush(roles);

    expect(await result).toEqual(roles);
  });

  it('should create a role', async () => {
    const result = firstValueFrom(service.createRole(roleRequest));

    const call = httpTesting.expectOne({ method: 'POST', url: rolesUrl });
    expect(call.request.body).toEqual(roleRequest);
    call.flush(MEMBER_ROLE_RESPONSE);

    expect(await result).toEqual(MEMBER_ROLE_RESPONSE);
  });

  it('should update a role', async () => {
    const result = firstValueFrom(service.updateRole(MEMBER_ROLE_RESPONSE.id, roleRequest));

    const call = httpTesting.expectOne({ method: 'PUT', url: roleUrl });
    expect(call.request.body).toEqual(roleRequest);
    call.flush(MEMBER_ROLE_RESPONSE);

    expect(await result).toEqual(MEMBER_ROLE_RESPONSE);
  });

  it('should delete a role', async () => {
    const result = firstValueFrom(service.deleteRole(MEMBER_ROLE_RESPONSE.id));

    httpTesting.expectOne({ method: 'DELETE', url: roleUrl }).flush(null);

    expect(await result).toBeNull();
  });
});
