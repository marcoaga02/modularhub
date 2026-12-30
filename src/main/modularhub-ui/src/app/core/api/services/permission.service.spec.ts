import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { firstValueFrom } from 'rxjs';
import { PermissionGroup, provideApi } from 'app/core/api/generated';
import { PermissionService } from 'app/core/api/services/permission.service';

describe('PermissionService', () => {
  const apiUrl = 'http://test/api';

  let service: PermissionService;
  let httpTesting: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting(), provideApi(apiUrl)],
    });
    service = TestBed.inject(PermissionService);
    httpTesting = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpTesting.verify();
  });

  it('should get the permission catalog grouped by provider', async () => {
    const catalog: PermissionGroup[] = [
      { namespace: 'CORE', icon: 'pi pi-server', permissions: ['CORE:ROLE_MANAGEMENT'] },
      {
        namespace: 'USER_MANAGEMENT',
        icon: 'pi pi-user',
        permissions: ['USER_MANAGEMENT:USER_READ'],
      },
    ];

    const result = firstValueFrom(service.getPermissionCatalog());

    const request = httpTesting.expectOne(`${apiUrl}/permissions`);
    expect(request.request.method).toBe('GET');
    request.flush(catalog);

    expect(await result).toEqual(catalog);
  });
});
