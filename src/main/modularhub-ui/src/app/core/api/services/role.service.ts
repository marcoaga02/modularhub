import { inject, Injectable } from '@angular/core';
import {
  RoleApiService,
  RoleCreateRequest,
  RoleResponse,
  RoleUpdateRequest,
} from 'app/core/api/generated';
import { UUID } from 'app/core/api/models/uuid';
import { Observable } from 'rxjs';

@Injectable({
  providedIn: 'root',
})
export class RoleService {
  private readonly roleApi = inject(RoleApiService);

  getAllRoles() {
    return this.roleApi.getAllRoles();
  }

  getRoleById(id: UUID): Observable<RoleResponse> {
    return this.roleApi.getRoleByUuid(id);
  }

  createRole(role: RoleCreateRequest) {
    return this.roleApi.createRole(role);
  }

  updateRole(id: UUID, role: RoleUpdateRequest) {
    return this.roleApi.updateRole(id, role);
  }

  deleteRole(id: UUID) {
    return this.roleApi.deleteRoleByUuid(id);
  }
}
