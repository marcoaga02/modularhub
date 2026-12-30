package com.marcoaga02.modularhub.modules.taskdule.api.controller;

import com.marcoaga02.modularhub.config.BaseControllerSecurityTest;
import com.marcoaga02.modularhub.modules.taskdule.domain.service.ProjectMemberService;
import com.marcoaga02.modularhub.modules.taskdule.security.ProjectPermissions;
import com.marcoaga02.modularhub.modules.taskdule.util.constant.TaskdulePermissions;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ProjectMemberController.class)
@Import(ProjectPermissions.class)
class ProjectMemberControllerSecurityTest extends BaseControllerSecurityTest {

    private static final String PROJECT_URL = "/taskdule/projects/project-uuid";
    private static final String MEMBERS_URL = PROJECT_URL + "/members";
    private static final String MEMBER_URL = MEMBERS_URL + "/user-uuid";

    private static final String CREATE_BODY = """
            {"userIds": ["user-uuid"], "roleId": "role-uuid"}
            """;

    private static final String UPDATE_BODY = """
            {"roleId": "role-uuid"}
            """;

    @MockitoBean
    private ProjectMemberService projectMemberService;

    @Nested
    class GetProjectMembers {

        private MockHttpServletRequestBuilder request() {
            return get(MEMBERS_URL);
        }

        @Test
        void getProjectMembers_shouldReturnOk_whenUserCanAccessTaskdule() throws Exception {
            performWithPermissions(request(), TaskdulePermissions.PROJECT_READ).andExpect(status().isOk());
        }

        @Test
        void getProjectMembers_shouldReturnForbidden_whenUserHasNoTaskdulePermission() throws Exception {
            assertForbidden(request(), OTHER_PERMISSION);

            verifyNoInteractions(projectMemberService);
        }

        @Test
        void getProjectMembers_shouldReturnUnauthorized_whenNotAuthenticated() throws Exception {
            assertUnauthorized(request());

            verifyNoInteractions(projectMemberService);
        }
    }

    @Nested
    class GetProjectMemberCandidates {

        private MockHttpServletRequestBuilder request() {
            return get(PROJECT_URL + "/member-candidates");
        }

        @Test
        void getProjectMemberCandidates_shouldReturnOk_whenUserCanAccessTaskdule() throws Exception {
            performWithPermissions(request(), TaskdulePermissions.PROJECT_READ).andExpect(status().isOk());
        }

        @Test
        void getProjectMemberCandidates_shouldReturnForbidden_whenUserHasNoTaskdulePermission() throws Exception {
            assertForbidden(request(), OTHER_PERMISSION);

            verifyNoInteractions(projectMemberService);
        }

        @Test
        void getProjectMemberCandidates_shouldReturnUnauthorized_whenNotAuthenticated() throws Exception {
            assertUnauthorized(request());

            verifyNoInteractions(projectMemberService);
        }
    }

    @Nested
    class AddProjectMembers {

        private MockHttpServletRequestBuilder request() {
            return post(MEMBERS_URL).contentType(MediaType.APPLICATION_JSON).content(CREATE_BODY);
        }

        @Test
        void addProjectMembers_shouldReturnCreated_whenUserCanAccessTaskdule() throws Exception {
            performWithPermissions(request(), TaskdulePermissions.PROJECT_READ).andExpect(status().isCreated());
        }

        @Test
        void addProjectMembers_shouldReturnForbidden_whenUserHasNoTaskdulePermission() throws Exception {
            assertForbidden(request(), OTHER_PERMISSION);

            verifyNoInteractions(projectMemberService);
        }

        @Test
        void addProjectMembers_shouldReturnUnauthorized_whenNotAuthenticated() throws Exception {
            assertUnauthorized(request());

            verifyNoInteractions(projectMemberService);
        }
    }

    @Nested
    class JoinProject {

        private MockHttpServletRequestBuilder request() {
            return post(PROJECT_URL + "/join");
        }

        @Test
        void joinProject_shouldReturnNoContent_whenUserHasJoinAllPermission() throws Exception {
            performWithPermissions(request(), TaskdulePermissions.PROJECT_JOIN_ALL).andExpect(status().isNoContent());
        }

        @Test
        void joinProject_shouldReturnForbidden_whenUserHasOnlyOtherTaskdulePermissions() throws Exception {
            assertForbidden(request(),
                    TaskdulePermissions.PROJECT_READ,
                    TaskdulePermissions.PROJECT_CREATE,
                    TaskdulePermissions.PROJECT_ROLE_MANAGE);

            verifyNoInteractions(projectMemberService);
        }

        @Test
        void joinProject_shouldReturnUnauthorized_whenNotAuthenticated() throws Exception {
            assertUnauthorized(request());

            verifyNoInteractions(projectMemberService);
        }
    }

    @Nested
    class UpdateProjectMember {

        private MockHttpServletRequestBuilder request() {
            return put(MEMBER_URL).contentType(MediaType.APPLICATION_JSON).content(UPDATE_BODY);
        }

        @Test
        void updateProjectMember_shouldReturnOk_whenUserCanAccessTaskdule() throws Exception {
            performWithPermissions(request(), TaskdulePermissions.PROJECT_READ).andExpect(status().isOk());
        }

        @Test
        void updateProjectMember_shouldReturnForbidden_whenUserHasNoTaskdulePermission() throws Exception {
            assertForbidden(request(), OTHER_PERMISSION);

            verifyNoInteractions(projectMemberService);
        }

        @Test
        void updateProjectMember_shouldReturnUnauthorized_whenNotAuthenticated() throws Exception {
            assertUnauthorized(request());

            verifyNoInteractions(projectMemberService);
        }
    }

    @Nested
    class RemoveProjectMember {

        private MockHttpServletRequestBuilder request() {
            return delete(MEMBER_URL);
        }

        @Test
        void removeProjectMember_shouldReturnNoContent_whenUserCanAccessTaskdule() throws Exception {
            performWithPermissions(request(), TaskdulePermissions.PROJECT_READ).andExpect(status().isNoContent());
        }

        @Test
        void removeProjectMember_shouldReturnForbidden_whenUserHasNoTaskdulePermission() throws Exception {
            assertForbidden(request(), OTHER_PERMISSION);

            verifyNoInteractions(projectMemberService);
        }

        @Test
        void removeProjectMember_shouldReturnUnauthorized_whenNotAuthenticated() throws Exception {
            assertUnauthorized(request());

            verifyNoInteractions(projectMemberService);
        }
    }
}
