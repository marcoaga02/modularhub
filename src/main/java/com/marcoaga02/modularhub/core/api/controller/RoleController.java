package com.marcoaga02.modularhub.core.api.controller;

import com.marcoaga02.modularhub.core.api.dto.RoleRequestDTO;
import com.marcoaga02.modularhub.core.api.dto.RoleResponseDTO;
import com.marcoaga02.modularhub.core.api.openapi.RoleApi;
import com.marcoaga02.modularhub.core.domain.service.RoleService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@PreAuthorize("@rolePermissions.canManageRoles()")
public class RoleController implements RoleApi {

    private final RoleService roleService;

    public RoleController(RoleService roleService) {
        this.roleService = roleService;
    }

    @Override
    public ResponseEntity<List<RoleResponseDTO>> getAllRoles() {
        // TODO delegare a roleService.getAllRoles()
        throw new UnsupportedOperationException("TODO");
    }

    @Override
    public ResponseEntity<RoleResponseDTO> getRoleByUuid(String uuid) {
        // TODO delegare a roleService.getRoleByUuid(uuid)
        throw new UnsupportedOperationException("TODO");
    }

    @Override
    public ResponseEntity<RoleResponseDTO> createRole(RoleRequestDTO roleRequestDTO) {
        // TODO delegare a roleService.createRole, risposta 201
        throw new UnsupportedOperationException("TODO");
    }

    @Override
    public ResponseEntity<RoleResponseDTO> updateRole(String uuid, RoleRequestDTO roleRequestDTO) {
        // TODO delegare a roleService.updateRole
        throw new UnsupportedOperationException("TODO");
    }

    @Override
    public ResponseEntity<Void> deleteRoleByUuid(String uuid) {
        // TODO delegare a roleService.deleteRole, risposta 204
        throw new UnsupportedOperationException("TODO");
    }
}
