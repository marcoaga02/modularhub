import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { firstValueFrom } from 'rxjs';

import { UserService } from 'app/modules/user-management/api/services/user.service';
import {
  provideApi,
  UserCreateRequest,
  UserResponse,
  UserSortField,
  UserUpdateRequest,
} from 'app/modules/user-management/api/generated';
import { Gender, Language, RoleSummary } from 'app/core/api/generated';
import { UserCriteria } from 'app/modules/user-management/api/user-criteria';
import { UUID } from 'app/core/api/models/uuid';
import { HttpHeader } from 'app/core/api/http-header';

describe('UserService', () => {
  const apiUrl = 'http://test/api';
  const userId = 'user-id' as UUID;
  const user: UserResponse = {
    id: userId,
    firstname: 'Mario',
    lastname: 'Rossi',
    gender: Gender.M,
    taxIdNumber: 'TAX',
    email: 'mario@test.it',
    username: 'mario',
    enabled: true,
    roles: [],
  };
  const updateRequest: UserUpdateRequest = {
    firstname: 'Mario',
    lastname: 'Rossi',
    gender: Gender.M,
    language: Language.En,
    taxIdNumber: 'TAX',
    email: 'mario@test.it',
    username: 'mario',
    enabled: true,
  };

  let service: UserService;
  let httpTesting: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting(), provideApi(apiUrl)],
    });
    service = TestBed.inject(UserService);
    httpTesting = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpTesting.verify();
  });

  it('should send criteria as query params and return the full response', async () => {
    const criteria = new UserCriteria(40, 20, { text: 'mario' }, UserSortField.Firstname);

    const result = firstValueFrom(service.getUsers(criteria));

    const request = httpTesting.expectOne((r) => r.url === `${apiUrl}/user-management/users`);
    expect(request.request.method).toBe('GET');
    expect(request.request.params.get('text')).toBe('mario');
    expect(request.request.params.get('page')).toBe('2');
    expect(request.request.params.get('size')).toBe('20');
    expect(request.request.params.get('sort')).toBe('firstname');
    request.flush([user], { headers: { [HttpHeader.TotalCount]: '1' } });

    const response = await result;
    expect(response.body).toEqual([user]);
    expect(response.headers.get(HttpHeader.TotalCount)).toBe('1');
  });

  it('should get a user by id', async () => {
    const result = firstValueFrom(service.getUserById(userId));

    const request = httpTesting.expectOne(`${apiUrl}/user-management/users/${userId}`);
    expect(request.request.method).toBe('GET');
    request.flush(user);

    expect(await result).toEqual(user);
  });

  it('should create a user', async () => {
    const createRequest: UserCreateRequest = { ...updateRequest, password: 'password' };

    const result = firstValueFrom(service.createUser(createRequest));

    const request = httpTesting.expectOne(`${apiUrl}/user-management/users`);
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual(createRequest);
    request.flush(user);

    expect(await result).toEqual(user);
  });

  it('should update a user', async () => {
    const result = firstValueFrom(service.updateUser(userId, updateRequest));

    const request = httpTesting.expectOne(`${apiUrl}/user-management/users/${userId}`);
    expect(request.request.method).toBe('PUT');
    expect(request.request.body).toEqual(updateRequest);
    request.flush(user);

    expect(await result).toEqual(user);
  });

  it('should update the roles of a user', async () => {
    const roleIds = ['role-id' as UUID];
    const result = firstValueFrom(service.updateUserRoles(userId, roleIds));

    const request = httpTesting.expectOne(`${apiUrl}/user-management/users/${userId}/roles`);
    expect(request.request.method).toBe('PUT');
    expect(request.request.body).toEqual({ roleIds });
    request.flush(user);

    expect(await result).toEqual(user);
  });

  it('should delete a user', async () => {
    const result = firstValueFrom(service.deleteUser(userId));

    const request = httpTesting.expectOne(`${apiUrl}/user-management/users/${userId}`);
    expect(request.request.method).toBe('DELETE');
    request.flush(null);

    await result;
  });

  it('should reset the password of a user', async () => {
    const result = firstValueFrom(service.resetPassword(userId));

    const request = httpTesting.expectOne(
      `${apiUrl}/user-management/users/${userId}/reset-password`,
    );
    expect(request.request.method).toBe('POST');
    request.flush(null);

    await result;
  });

  it('should get the assignable roles', async () => {
    const roles: RoleSummary[] = [
      {
        id: 'role-id' as UUID,
        namespace: 'USER_MANAGEMENT',
        admin: false,
        system: false,
        translations: [
          { language: Language.En, name: 'Operators', description: 'Operators description' },
        ],
      },
    ];
    const result = firstValueFrom(service.getAssignableRoles());

    const request = httpTesting.expectOne(`${apiUrl}/user-management/users/assignable-roles`);
    expect(request.request.method).toBe('GET');
    request.flush(roles);

    expect(await result).toEqual(roles);
  });
});
