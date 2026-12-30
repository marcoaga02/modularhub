package com.marcoaga02.modularhub.modules.taskdule.api.controller;

import com.marcoaga02.modularhub.modules.taskdule.api.dto.ProjectMemberCandidateResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.ProjectMemberCreateRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.ProjectMemberResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.ProjectMemberUpdateRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.openapi.ProjectMemberApi;
import com.marcoaga02.modularhub.modules.taskdule.domain.service.ProjectMemberService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class ProjectMemberController implements ProjectMemberApi {

    private final ProjectMemberService projectMemberService;

    public ProjectMemberController(ProjectMemberService projectMemberService) {
        this.projectMemberService = projectMemberService;
    }

    @Override
    @PreAuthorize("@projectPermissions.canAccessProjects()")
    public ResponseEntity<List<ProjectMemberResponseDTO>> getProjectMembers(String projectUuid) {
        return ResponseEntity.ok(projectMemberService.getMembers(projectUuid));
    }

    @Override
    @PreAuthorize("@projectPermissions.canAccessProjects()")
    public ResponseEntity<List<ProjectMemberCandidateResponseDTO>> getProjectMemberCandidates(String projectUuid) {
        return ResponseEntity.ok(projectMemberService.getCandidates(projectUuid));
    }

    @Override
    @PreAuthorize("@projectPermissions.canAccessProjects()")
    public ResponseEntity<List<ProjectMemberResponseDTO>> addProjectMembers(String projectUuid,
                                                                            ProjectMemberCreateRequestDTO members) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(projectMemberService.addMembers(projectUuid, members));
    }

    @Override
    @PreAuthorize("@projectPermissions.canJoinAllProjects()")
    public ResponseEntity<Void> joinProject(String projectUuid) {
        projectMemberService.joinProject(projectUuid);

        return ResponseEntity.noContent().build();
    }

    @Override
    @PreAuthorize("@projectPermissions.canAccessProjects()")
    public ResponseEntity<ProjectMemberResponseDTO> updateProjectMember(String projectUuid, String userUuid,
                                                                        ProjectMemberUpdateRequestDTO member) {
        return ResponseEntity.ok(projectMemberService.updateMember(projectUuid, userUuid, member));
    }

    @Override
    @PreAuthorize("@projectPermissions.canAccessProjects()")
    public ResponseEntity<Void> removeProjectMember(String projectUuid, String userUuid) {
        projectMemberService.removeMember(projectUuid, userUuid);

        return ResponseEntity.noContent().build();
    }

}
