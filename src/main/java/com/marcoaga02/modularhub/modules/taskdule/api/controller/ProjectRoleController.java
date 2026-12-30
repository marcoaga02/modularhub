package com.marcoaga02.modularhub.modules.taskdule.api.controller;

import com.marcoaga02.modularhub.modules.taskdule.api.dto.ProjectRoleRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.ProjectRoleResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.openapi.ProjectRoleApi;
import com.marcoaga02.modularhub.modules.taskdule.domain.service.ProjectRoleService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class ProjectRoleController implements ProjectRoleApi {

    private final ProjectRoleService projectRoleService;

    public ProjectRoleController(ProjectRoleService projectRoleService) {
        this.projectRoleService = projectRoleService;
    }

    @Override
    @PreAuthorize("@projectRolePermissions.canReadProjectRoles()")
    public ResponseEntity<List<ProjectRoleResponseDTO>> getAllProjectRoles() {
        return ResponseEntity.ok(projectRoleService.getAllRoles());
    }

    @Override
    @PreAuthorize("@projectRolePermissions.canManageProjectRoles()")
    public ResponseEntity<ProjectRoleResponseDTO> createProjectRole(ProjectRoleRequestDTO role) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(projectRoleService.createRole(role));
    }

    @Override
    @PreAuthorize("@projectRolePermissions.canManageProjectRoles()")
    public ResponseEntity<ProjectRoleResponseDTO> updateProjectRole(String roleUuid, ProjectRoleRequestDTO role) {
        return ResponseEntity.ok(projectRoleService.updateRole(roleUuid, role));
    }

    @Override
    @PreAuthorize("@projectRolePermissions.canManageProjectRoles()")
    public ResponseEntity<Void> deleteProjectRole(String roleUuid) {
        projectRoleService.deleteRole(roleUuid);

        return ResponseEntity.noContent().build();
    }

}
