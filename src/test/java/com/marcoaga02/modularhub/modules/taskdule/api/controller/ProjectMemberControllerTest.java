package com.marcoaga02.modularhub.modules.taskdule.api.controller;

import com.marcoaga02.modularhub.config.BaseControllerTest;
import com.marcoaga02.modularhub.core.api.exception.CoreExceptionCodes;
import com.marcoaga02.modularhub.core.api.exception.GlobalExceptionHandler;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.ProjectMemberCandidateResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.ProjectMemberCreateRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.ProjectMemberResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.ProjectMemberUpdateRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.ProjectRoleSummaryDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.TaskduleExceptionCodes;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.member.LastProjectAdminException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.member.ProjectAlreadyJoinedException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.member.ProjectMemberAlreadyExistsException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.member.ProjectMemberNotEligibleException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.project.ProjectPermissionRequiredException;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.ProjectPermission;
import com.marcoaga02.modularhub.modules.taskdule.domain.service.ProjectMemberService;
import com.marcoaga02.modularhub.modules.taskdule.security.ProjectPermissions;
import com.marcoaga02.modularhub.modules.taskdule.util.constant.TaskdulePermissions;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Set;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ProjectMemberController.class)
@Import(ProjectPermissions.class)
class ProjectMemberControllerTest extends BaseControllerTest {

    private static final String PROJECT_ID = "project-id";
    private static final String USER_ID = "user-id";
    private static final String ROLE_ID = "role-id";
    private static final String MEMBERS = "/taskdule/projects/{projectUuid}/members";
    private static final String MEMBER = MEMBERS + "/{userUuid}";
    private static final String CANDIDATES = "/taskdule/projects/{projectUuid}/member-candidates";
    private static final String FIELDS = "$.params." + GlobalExceptionHandler.FIELDS_PARAM;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private ProjectMemberService projectMemberService;

    @Nested
    class GetProjectMembers {

        @Test
        void getProjectMembers_shouldReturnTheMembers() throws Exception {
            when(projectMemberService.getMembers(PROJECT_ID)).thenReturn(List.of(member()));

            performWithPermissions(get(MEMBERS, PROJECT_ID), TaskdulePermissions.PROJECT_READ)
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(1))
                    .andExpect(jsonPath("$[0].userId").value(USER_ID))
                    .andExpect(jsonPath("$[0].firstname").value("Mario"))
                    .andExpect(jsonPath("$[0].lastname").value("Rossi"))
                    .andExpect(jsonPath("$[0].username").value("m.rossi"))
                    .andExpect(jsonPath("$[0].role.id").value(ROLE_ID));
        }
    }

    @Nested
    class GetProjectMemberCandidates {

        @Test
        void getProjectMemberCandidates_shouldReturnTheCandidates() throws Exception {
            when(projectMemberService.getCandidates(PROJECT_ID)).thenReturn(List.of(
                    new ProjectMemberCandidateResponseDTO().userId(USER_ID).username("m.rossi")));

            performWithPermissions(get(CANDIDATES, PROJECT_ID), TaskdulePermissions.PROJECT_READ)
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(1))
                    .andExpect(jsonPath("$[0].userId").value(USER_ID))
                    .andExpect(jsonPath("$[0].username").value("m.rossi"));
        }

        @Test
        void getProjectMemberCandidates_shouldReturnForbidden_whenUserLacksTheProjectPermission() throws Exception {
            when(projectMemberService.getCandidates(PROJECT_ID))
                    .thenThrow(new ProjectPermissionRequiredException(PROJECT_ID, ProjectPermission.MEMBER_MANAGE));

            performWithPermissions(get(CANDIDATES, PROJECT_ID), TaskdulePermissions.PROJECT_READ)
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.errorCode").value(TaskduleExceptionCodes.Model.Project.PERMISSION_REQUIRED));
        }
    }

    @Nested
    class AddProjectMembers {

        @Test
        void addProjectMembers_shouldReturnTheAddedMembers() throws Exception {
            when(projectMemberService.addMembers(PROJECT_ID, createRequest())).thenReturn(List.of(member()));

            performWithPermissions(json(post(MEMBERS, PROJECT_ID), createRequest()), TaskdulePermissions.PROJECT_READ)
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.length()").value(1))
                    .andExpect(jsonPath("$[0].userId").value(USER_ID));
        }

        @Test
        void addProjectMembers_shouldReturnBadRequest_whenUsersAndRoleAreMissing() throws Exception {
            performWithPermissions(json(post(MEMBERS, PROJECT_ID), new ProjectMemberCreateRequestDTO()),
                    TaskdulePermissions.PROJECT_READ)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errorCode").value(CoreExceptionCodes.Validation.INVALID_FIELDS))
                    .andExpect(jsonPath(FIELDS, containsInAnyOrder("userIds", "roleId")));

            verifyNoInteractions(projectMemberService);
        }

        @Test
        void addProjectMembers_shouldReturnBadRequest_whenThereAreNoUsers() throws Exception {
            performWithPermissions(json(post(MEMBERS, PROJECT_ID), createRequest().userIds(Set.of())),
                    TaskdulePermissions.PROJECT_READ)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath(FIELDS, containsInAnyOrder("userIds")));

            verifyNoInteractions(projectMemberService);
        }

        @Test
        void addProjectMembers_shouldReturnConflict_whenUserIsAlreadyAMember() throws Exception {
            when(projectMemberService.addMembers(PROJECT_ID, createRequest()))
                    .thenThrow(new ProjectMemberAlreadyExistsException(Set.of(USER_ID)));

            performWithPermissions(json(post(MEMBERS, PROJECT_ID), createRequest()), TaskdulePermissions.PROJECT_READ)
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.errorCode")
                            .value(TaskduleExceptionCodes.Model.ProjectMember.ALREADY_EXISTS));
        }

        @Test
        void addProjectMembers_shouldReturnBadRequest_whenUserIsNotEligible() throws Exception {
            when(projectMemberService.addMembers(PROJECT_ID, createRequest()))
                    .thenThrow(new ProjectMemberNotEligibleException(Set.of(USER_ID)));

            performWithPermissions(json(post(MEMBERS, PROJECT_ID), createRequest()), TaskdulePermissions.PROJECT_READ)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errorCode").value(TaskduleExceptionCodes.Model.ProjectMember.NOT_ELIGIBLE));
        }
    }

    @Nested
    class JoinProject {

        private static final String JOIN = "/taskdule/projects/{projectUuid}/join";

        @Test
        void joinProject_shouldAddTheCurrentUserToTheProject() throws Exception {
            performWithPermissions(post(JOIN, PROJECT_ID), TaskdulePermissions.PROJECT_JOIN_ALL)
                    .andExpect(status().isNoContent());

            verify(projectMemberService).joinProject(PROJECT_ID);
        }

        @Test
        void joinProject_shouldReturnConflict_whenUserIsAlreadyAMember() throws Exception {
            doThrow(new ProjectAlreadyJoinedException(PROJECT_ID)).when(projectMemberService).joinProject(PROJECT_ID);

            performWithPermissions(post(JOIN, PROJECT_ID), TaskdulePermissions.PROJECT_JOIN_ALL)
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.errorCode")
                            .value(TaskduleExceptionCodes.Model.ProjectMember.ALREADY_JOINED));
        }
    }

    @Nested
    class UpdateProjectMember {

        @Test
        void updateProjectMember_shouldReturnTheUpdatedMember() throws Exception {
            when(projectMemberService.updateMember(PROJECT_ID, USER_ID, updateRequest())).thenReturn(member());

            performWithPermissions(json(put(MEMBER, PROJECT_ID, USER_ID), updateRequest()),
                    TaskdulePermissions.PROJECT_READ)
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.userId").value(USER_ID));
        }

        @Test
        void updateProjectMember_shouldReturnBadRequest_whenRoleIsMissing() throws Exception {
            performWithPermissions(json(put(MEMBER, PROJECT_ID, USER_ID), new ProjectMemberUpdateRequestDTO()),
                    TaskdulePermissions.PROJECT_READ)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath(FIELDS, containsInAnyOrder("roleId")));

            verifyNoInteractions(projectMemberService);
        }

        @Test
        void updateProjectMember_shouldReturnForbidden_whenMemberIsTheLastAdmin() throws Exception {
            when(projectMemberService.updateMember(PROJECT_ID, USER_ID, updateRequest()))
                    .thenThrow(new LastProjectAdminException(USER_ID));

            performWithPermissions(json(put(MEMBER, PROJECT_ID, USER_ID), updateRequest()),
                    TaskdulePermissions.PROJECT_READ)
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.errorCode").value(TaskduleExceptionCodes.Model.ProjectMember.LAST_ADMIN));
        }
    }

    @Nested
    class RemoveProjectMember {

        @Test
        void removeProjectMember_shouldRemoveTheMember() throws Exception {
            performWithPermissions(delete(MEMBER, PROJECT_ID, USER_ID), TaskdulePermissions.PROJECT_READ)
                    .andExpect(status().isNoContent());

            verify(projectMemberService).removeMember(PROJECT_ID, USER_ID);
        }

        @Test
        void removeProjectMember_shouldReturnForbidden_whenMemberIsTheLastAdmin() throws Exception {
            doThrow(new LastProjectAdminException(USER_ID))
                    .when(projectMemberService).removeMember(PROJECT_ID, USER_ID);

            performWithPermissions(delete(MEMBER, PROJECT_ID, USER_ID), TaskdulePermissions.PROJECT_READ)
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.errorCode").value(TaskduleExceptionCodes.Model.ProjectMember.LAST_ADMIN));
        }
    }

    private MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, Object body) {
        return request.contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(body));
    }

    private static ProjectMemberCreateRequestDTO createRequest() {
        return new ProjectMemberCreateRequestDTO().userIds(Set.of(USER_ID)).roleId(ROLE_ID);
    }

    private static ProjectMemberUpdateRequestDTO updateRequest() {
        return new ProjectMemberUpdateRequestDTO().roleId(ROLE_ID);
    }

    private static ProjectMemberResponseDTO member() {
        return new ProjectMemberResponseDTO().userId(USER_ID).firstname("Mario").lastname("Rossi")
                .username("m.rossi").role(new ProjectRoleSummaryDTO().id(ROLE_ID));
    }
}
