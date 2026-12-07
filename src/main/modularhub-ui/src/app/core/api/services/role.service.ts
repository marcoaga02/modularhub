import { inject, Injectable } from '@angular/core';
import { RoleApiService, RoleRequest } from 'app/core/api/generated';
import { UUID } from 'app/core/api/models/uuid';

@Injectable({
  providedIn: 'root',
})
export class RoleService {
  private readonly roleApi = inject(RoleApiService);

  getAllRoles() {
    return this.roleApi.getAllRoles();
  }

  getRoleById(id: UUID) {
    return this.roleApi.getRoleByUuid(id);
  }

  createRole(role: RoleRequest) {
    return this.roleApi.createRole(role);
  }

  updateRole(id: UUID, role: RoleRequest) {
    return this.roleApi.updateRole(id, role);
  }

  deleteRole(id: UUID) {
    return this.roleApi.deleteRoleByUuid(id);
  }
}
