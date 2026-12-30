package com.marcoaga02.modularhub.modules.taskdule.api.controller;

import com.marcoaga02.modularhub.core.util.PageResponseEntity;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.JoinableProjectResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.ProjectCreateRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.ProjectCriteriaDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.ProjectResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.ProjectUpdateRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.openapi.ProjectApi;
import com.marcoaga02.modularhub.modules.taskdule.domain.service.ProjectService;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class ProjectController implements ProjectApi {

    private final ProjectService projectService;

    public ProjectController(ProjectService projectService) {
        this.projectService = projectService;
    }

    @Override
    @PreAuthorize("@projectPermissions.canAccessProjects()")
    public ResponseEntity<List<ProjectResponseDTO>> getAllProjects(String text, Pageable pageable) {
        return PageResponseEntity.fromPage(projectService.getAllProjects(new ProjectCriteriaDTO(text), pageable));
    }

    @Override
    @PreAuthorize("@projectPermissions.canJoinAllProjects()")
    public ResponseEntity<List<JoinableProjectResponseDTO>> getJoinableProjects(String text, Pageable pageable) {
        return PageResponseEntity.fromPage(projectService.getJoinableProjects(new ProjectCriteriaDTO(text), pageable));
    }

    @Override
    @PreAuthorize("@projectPermissions.canAccessProjects()")
    public ResponseEntity<ProjectResponseDTO> getProjectByUuid(String projectUuid) {
        return ResponseEntity.ok(projectService.getProject(projectUuid));
    }

    @Override
    @PreAuthorize("@projectPermissions.canCreateProjects()")
    public ResponseEntity<ProjectResponseDTO> createProject(ProjectCreateRequestDTO project) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(projectService.createProject(project));
    }

    @Override
    @PreAuthorize("@projectPermissions.canAccessProjects()")
    public ResponseEntity<ProjectResponseDTO> updateProject(String projectUuid, ProjectUpdateRequestDTO project) {
        return ResponseEntity.ok(projectService.updateProject(projectUuid, project));
    }

    @Override
    @PreAuthorize("@projectPermissions.canAccessProjects()")
    public ResponseEntity<Void> deleteProjectByUuid(String projectUuid) {
        projectService.deleteProject(projectUuid);

        return ResponseEntity.noContent().build();
    }

}
