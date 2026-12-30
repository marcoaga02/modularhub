package com.marcoaga02.modularhub.modules.taskdule.api.controller;

import com.marcoaga02.modularhub.config.BaseControllerSecurityTest;
import com.marcoaga02.modularhub.modules.taskdule.domain.service.ProjectService;
import com.marcoaga02.modularhub.modules.taskdule.security.ProjectPermissions;
import com.marcoaga02.modularhub.modules.taskdule.util.constant.TaskdulePermissions;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ProjectController.class)
@Import(ProjectPermissions.class)
class ProjectControllerSecurityTest extends BaseControllerSecurityTest {

    private static final String PROJECT_URL = "/taskdule/projects/project-uuid";

    private static final String CREATE_BODY = """
            {
                "name": "Alpha",
                "description": "First project",
                "code": "ALPHA"
            }
            """;

    private static final String UPDATE_BODY = """
            {
                "name": "Alpha",
                "description": "First project"
            }
            """;

    @MockitoBean
    private ProjectService projectService;

    @Nested
    class GetAllProjects {

        private MockHttpServletRequestBuilder request() {
            return get("/taskdule/projects");
        }

        @ParameterizedTest
        @ValueSource(strings = {
                TaskdulePermissions.PROJECT_READ,
                TaskdulePermissions.PROJECT_CREATE,
                TaskdulePermissions.PROJECT_JOIN_ALL,
                TaskdulePermissions.PROJECT_ROLE_MANAGE,
                TaskdulePermissions.DEFAULT_WORKFLOW_MANAGE
        })
        void getAllProjects_shouldReturnOk_whenUserHasAnyTaskdulePermission(String permission) throws Exception {
            when(projectService.getAllProjects(any(), any())).thenReturn(Page.empty());

            performWithPermissions(request(), permission).andExpect(status().isOk());
        }

        @Test
        void getAllProjects_shouldReturnForbidden_whenUserHasNoTaskdulePermission() throws Exception {
            assertForbidden(request(), OTHER_PERMISSION);

            verifyNoInteractions(projectService);
        }

        @Test
        void getAllProjects_shouldReturnUnauthorized_whenNotAuthenticated() throws Exception {
            assertUnauthorized(request());

            verifyNoInteractions(projectService);
        }
    }

    @Nested
    class GetJoinableProjects {

        private MockHttpServletRequestBuilder request() {
            return get("/taskdule/joinable-projects");
        }

        @Test
        void getJoinableProjects_shouldReturnOk_whenUserHasJoinAllPermission() throws Exception {
            when(projectService.getJoinableProjects(any(), any())).thenReturn(Page.empty());

            performWithPermissions(request(), TaskdulePermissions.PROJECT_JOIN_ALL).andExpect(status().isOk());
        }

        @Test
        void getJoinableProjects_shouldReturnForbidden_whenUserHasOnlyOtherTaskdulePermissions() throws Exception {
            assertForbidden(request(),
                    TaskdulePermissions.PROJECT_READ,
                    TaskdulePermissions.PROJECT_CREATE,
                    TaskdulePermissions.PROJECT_ROLE_MANAGE);

            verifyNoInteractions(projectService);
        }

        @Test
        void getJoinableProjects_shouldReturnUnauthorized_whenNotAuthenticated() throws Exception {
            assertUnauthorized(request());

            verifyNoInteractions(projectService);
        }
    }

    @Nested
    class GetProjectByUuid {

        private MockHttpServletRequestBuilder request() {
            return get(PROJECT_URL);
        }

        @ParameterizedTest
        @ValueSource(strings = {
                TaskdulePermissions.PROJECT_READ,
                TaskdulePermissions.PROJECT_CREATE,
                TaskdulePermissions.PROJECT_JOIN_ALL,
                TaskdulePermissions.PROJECT_ROLE_MANAGE,
                TaskdulePermissions.DEFAULT_WORKFLOW_MANAGE
        })
        void getProjectByUuid_shouldReturnOk_whenUserHasAnyTaskdulePermission(String permission) throws Exception {
            performWithPermissions(request(), permission).andExpect(status().isOk());
        }

        @Test
        void getProjectByUuid_shouldReturnForbidden_whenUserHasNoTaskdulePermission() throws Exception {
            assertForbidden(request(), OTHER_PERMISSION);

            verifyNoInteractions(projectService);
        }

        @Test
        void getProjectByUuid_shouldReturnUnauthorized_whenNotAuthenticated() throws Exception {
            assertUnauthorized(request());

            verifyNoInteractions(projectService);
        }
    }

    @Nested
    class CreateProject {

        private MockHttpServletRequestBuilder request() {
            return post("/taskdule/projects")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(CREATE_BODY);
        }

        @Test
        void createProject_shouldReturnCreated_whenUserHasCreatePermission() throws Exception {
            performWithPermissions(request(), TaskdulePermissions.PROJECT_CREATE).andExpect(status().isCreated());
        }

        @Test
        void createProject_shouldReturnForbidden_whenUserHasOnlyOtherTaskdulePermissions() throws Exception {
            assertForbidden(request(),
                    TaskdulePermissions.PROJECT_READ,
                    TaskdulePermissions.PROJECT_JOIN_ALL);

            verifyNoInteractions(projectService);
        }

        @Test
        void createProject_shouldReturnUnauthorized_whenNotAuthenticated() throws Exception {
            assertUnauthorized(request());

            verifyNoInteractions(projectService);
        }
    }

    @Nested
    class UpdateProject {

        private MockHttpServletRequestBuilder request() {
            return put(PROJECT_URL)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(UPDATE_BODY);
        }

        @Test
        void updateProject_shouldReturnOk_whenUserCanAccessTaskdule() throws Exception {
            performWithPermissions(request(), TaskdulePermissions.PROJECT_READ).andExpect(status().isOk());
        }

        @Test
        void updateProject_shouldReturnForbidden_whenUserHasNoTaskdulePermission() throws Exception {
            assertForbidden(request(), OTHER_PERMISSION);

            verifyNoInteractions(projectService);
        }

        @Test
        void updateProject_shouldReturnUnauthorized_whenNotAuthenticated() throws Exception {
            assertUnauthorized(request());

            verifyNoInteractions(projectService);
        }
    }

    @Nested
    class DeleteProjectByUuid {

        private MockHttpServletRequestBuilder request() {
            return delete(PROJECT_URL);
        }

        @Test
        void deleteProjectByUuid_shouldReturnNoContent_whenUserCanAccessTaskdule() throws Exception {
            performWithPermissions(request(), TaskdulePermissions.PROJECT_READ).andExpect(status().isNoContent());
        }

        @Test
        void deleteProjectByUuid_shouldReturnForbidden_whenUserHasNoTaskdulePermission() throws Exception {
            assertForbidden(request(), OTHER_PERMISSION);

            verifyNoInteractions(projectService);
        }

        @Test
        void deleteProjectByUuid_shouldReturnUnauthorized_whenNotAuthenticated() throws Exception {
            assertUnauthorized(request());

            verifyNoInteractions(projectService);
        }
    }
}
