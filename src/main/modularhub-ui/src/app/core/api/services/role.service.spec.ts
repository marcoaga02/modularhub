import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { firstValueFrom } from 'rxjs';
import {
  Language,
  provideApi,
  RoleCreateRequest,
  RoleResponse,
  RoleUpdateRequest,
} from 'app/core/api/generated';
import { RoleService } from 'app/core/api/services/role.service';
import { UUID } from 'app/core/api/models/uuid';

describe('RoleService', () => {
  const apiUrl = 'http://test/api';
  const roleId = 'role-id' as UUID;
  const translations = [
    { language: Language.En, name: 'Operators', description: 'Front office' },
    { language: Language.It, name: 'Operatori', description: 'Sportello' },
  ];
  const role: RoleResponse = {
    id: roleId,
    namespace: 'USER_MANAGEMENT',
    admin: false,
    system: false,
    translations,
    permissions: ['USER_MANAGEMENT:USER_READ'],
    userCount: 2,
  };
  const createRequest: RoleCreateRequest = {
    namespace: 'USER_MANAGEMENT',
    translations,
    permissions: ['USER_MANAGEMENT:USER_READ'],
  };
  const updateRequest: RoleUpdateRequest = {
    translations,
    permissions: ['USER_MANAGEMENT:USER_READ'],
  };

  let service: RoleService;
  let httpTesting: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting(), provideApi(apiUrl)],
    });
    service = TestBed.inject(RoleService);
    httpTesting = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpTesting.verify();
  });

  it('should get all the roles', async () => {
    const result = firstValueFrom(service.getAllRoles());

    const request = httpTesting.expectOne(`${apiUrl}/roles`);
    expect(request.request.method).toBe('GET');
    request.flush([role]);

    expect(await result).toEqual([role]);
  });

  it('should get a role by id', async () => {
    const result = firstValueFrom(service.getRoleById(roleId));

    const request = httpTesting.expectOne(`${apiUrl}/roles/${roleId}`);
    expect(request.request.method).toBe('GET');
    request.flush(role);

    expect(await result).toEqual(role);
  });

  it('should create a role', async () => {
    const result = firstValueFrom(service.createRole(createRequest));

    const request = httpTesting.expectOne(`${apiUrl}/roles`);
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual(createRequest);
    request.flush(role);

    expect(await result).toEqual(role);
  });

  it('should update a role', async () => {
    const result = firstValueFrom(service.updateRole(roleId, updateRequest));

    const request = httpTesting.expectOne(`${apiUrl}/roles/${roleId}`);
    expect(request.request.method).toBe('PUT');
    expect(request.request.body).toEqual(updateRequest);
    request.flush(role);

    expect(await result).toEqual(role);
  });

  it('should delete a role', async () => {
    const result = firstValueFrom(service.deleteRole(roleId));

    const request = httpTesting.expectOne(`${apiUrl}/roles/${roleId}`);
    expect(request.request.method).toBe('DELETE');
    request.flush(null, { status: 204, statusText: 'No Content' });

    await result;
  });
});
