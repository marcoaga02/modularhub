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
    public ResponseEntity<List<ProjectMemberResponseDTO>> getProjectMembers(String uuid) {
        return ResponseEntity.ok(projectMemberService.getMembers(uuid));
    }

    @Override
    @PreAuthorize("@projectPermissions.canAccessProjects()")
    public ResponseEntity<List<ProjectMemberCandidateResponseDTO>> getProjectMemberCandidates(String uuid) {
        return ResponseEntity.ok(projectMemberService.getCandidates(uuid));
    }

    @Override
    @PreAuthorize("@projectPermissions.canAccessProjects()")
    public ResponseEntity<List<ProjectMemberResponseDTO>> addProjectMembers(String uuid,
                                                                            ProjectMemberCreateRequestDTO members) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(projectMemberService.addMembers(uuid, members));
    }

    @Override
    @PreAuthorize("@projectPermissions.canAccessProjects()")
    public ResponseEntity<ProjectMemberResponseDTO> updateProjectMember(String uuid, String userUuid,
                                                                        ProjectMemberUpdateRequestDTO member) {
        return ResponseEntity.ok(projectMemberService.updateMember(uuid, userUuid, member));
    }

    @Override
    @PreAuthorize("@projectPermissions.canAccessProjects()")
    public ResponseEntity<Void> removeProjectMember(String uuid, String userUuid) {
        projectMemberService.removeMember(uuid, userUuid);

        return ResponseEntity.noContent().build();
    }

}
