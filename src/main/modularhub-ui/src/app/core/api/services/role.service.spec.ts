import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { firstValueFrom } from 'rxjs';
import { provideApi, RoleRequest, RoleResponse } from 'app/core/api/generated';
import { RoleService } from 'app/core/api/services/role.service';
import { UUID } from 'app/core/api/models/uuid';

describe('RoleService', () => {
  const apiUrl = 'http://test/api';
  const roleId = 'role-id' as UUID;
  const role: RoleResponse = {
    id: roleId,
    name: 'Operators',
    description: 'Front office',
    system: false,
    permissions: ['USER_MANAGEMENT'],
  };
  const roleRequest: RoleRequest = {
    name: 'Operators',
    description: 'Front office',
    permissions: ['USER_MANAGEMENT'],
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
    const result = firstValueFrom(service.createRole(roleRequest));

    const request = httpTesting.expectOne(`${apiUrl}/roles`);
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual(roleRequest);
    request.flush(role);

    expect(await result).toEqual(role);
  });

  it('should update a role', async () => {
    const result = firstValueFrom(service.updateRole(roleId, roleRequest));

    const request = httpTesting.expectOne(`${apiUrl}/roles/${roleId}`);
    expect(request.request.method).toBe('PUT');
    expect(request.request.body).toEqual(roleRequest);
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
