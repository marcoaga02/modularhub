package com.marcoaga02.modularhub.core.api.controller;

import com.marcoaga02.modularhub.core.api.dto.PermissionGroupDTO;
import com.marcoaga02.modularhub.core.api.openapi.PermissionApi;
import com.marcoaga02.modularhub.core.domain.service.PermissionService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@PreAuthorize("@rolePermissions.canManageRoles()")
public class PermissionController implements PermissionApi {

    private final PermissionService permissionService;

    public PermissionController(PermissionService permissionService) {
        this.permissionService = permissionService;
    }

    @Override
    public ResponseEntity<List<PermissionGroupDTO>> getPermissionCatalog() {
        // TODO delegare a permissionService.getPermissionCatalog()
        throw new UnsupportedOperationException("TODO");
    }
}
