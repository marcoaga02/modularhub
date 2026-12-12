package com.marcoaga02.modularhub.core.api.controller;

import com.marcoaga02.modularhub.core.api.dto.RoleCreateRequestDTO;
import com.marcoaga02.modularhub.core.api.dto.RoleResponseDTO;
import com.marcoaga02.modularhub.core.api.dto.RoleUpdateRequestDTO;
import com.marcoaga02.modularhub.core.api.openapi.RoleApi;
import com.marcoaga02.modularhub.core.domain.service.RoleService;
import org.springframework.http.HttpStatus;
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
        return ResponseEntity.ok(roleService.getAllRoles());
    }

    @Override
    public ResponseEntity<RoleResponseDTO> getRoleByUuid(String uuid) {
        return ResponseEntity.ok(roleService.getRoleByUuid(uuid));
    }

    @Override
    public ResponseEntity<RoleResponseDTO> createRole(RoleCreateRequestDTO roleCreateRequestDTO) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(roleService.createRole(roleCreateRequestDTO));
    }

    @Override
    public ResponseEntity<RoleResponseDTO> updateRole(String uuid, RoleUpdateRequestDTO roleUpdateRequestDTO) {
        return ResponseEntity.ok(roleService.updateRole(uuid, roleUpdateRequestDTO));
    }

    @Override
    public ResponseEntity<Void> deleteRoleByUuid(String uuid) {
        roleService.deleteRole(uuid);

        return ResponseEntity.noContent().build();
    }
}
