import { inject, Injectable } from '@angular/core';
import { PermissionApiService } from 'app/core/api/generated';

@Injectable({
  providedIn: 'root',
})
export class PermissionService {
  private readonly permissionApi = inject(PermissionApiService);

  getPermissionCatalog() {
    return this.permissionApi.getPermissionCatalog();
  }
}
