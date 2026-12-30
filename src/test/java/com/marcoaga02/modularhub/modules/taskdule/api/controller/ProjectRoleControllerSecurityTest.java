package com.marcoaga02.modularhub.modules.taskdule.api.controller;

import com.marcoaga02.modularhub.config.BaseControllerSecurityTest;
import com.marcoaga02.modularhub.modules.taskdule.domain.service.ProjectRoleService;
import com.marcoaga02.modularhub.modules.taskdule.security.ProjectRolePermissions;
import com.marcoaga02.modularhub.modules.taskdule.util.constant.TaskdulePermissions;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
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

@WebMvcTest(ProjectRoleController.class)
@Import(ProjectRolePermissions.class)
class ProjectRoleControllerSecurityTest extends BaseControllerSecurityTest {

    private static final String ROLES_URL = "/taskdule/project-roles";
    private static final String ROLE_URL = ROLES_URL + "/role-uuid";
    private static final String BODY = """
            {
                "translations": [
                    {"language": "en", "name": "Editor", "description": "Edits the tasks"},
                    {"language": "it", "name": "Redattore", "description": "Modifica i task"}
                ],
                "permissions": ["TASK_UPDATE"]
            }
            """;

    @MockitoBean
    private ProjectRoleService projectRoleService;

    @Nested
    class GetAllProjectRoles {

        private MockHttpServletRequestBuilder request() {
            return get(ROLES_URL);
        }

        @ParameterizedTest
        @ValueSource(strings = {
                TaskdulePermissions.PROJECT_READ,
                TaskdulePermissions.PROJECT_CREATE,
                TaskdulePermissions.PROJECT_JOIN_ALL,
                TaskdulePermissions.PROJECT_ROLE_MANAGE,
                TaskdulePermissions.DEFAULT_WORKFLOW_MANAGE
        })
        void getAllProjectRoles_shouldReturnOk_whenUserHasAnyTaskdulePermission(String permission) throws Exception {
            performWithPermissions(request(), permission).andExpect(status().isOk());
        }

        @Test
        void getAllProjectRoles_shouldReturnForbidden_whenUserHasNoTaskdulePermission() throws Exception {
            assertForbidden(request(), OTHER_PERMISSION);

            verifyNoInteractions(projectRoleService);
        }

        @Test
        void getAllProjectRoles_shouldReturnUnauthorized_whenNotAuthenticated() throws Exception {
            assertUnauthorized(request());

            verifyNoInteractions(projectRoleService);
        }
    }

    @Nested
    class CreateProjectRole {

        private MockHttpServletRequestBuilder request() {
            return post(ROLES_URL).contentType(MediaType.APPLICATION_JSON).content(BODY);
        }

        @Test
        void createProjectRole_shouldSucceed_whenUserHasRoleManagePermission() throws Exception {
            performWithPermissions(request(), TaskdulePermissions.PROJECT_ROLE_MANAGE).andExpect(status().isCreated());
        }

        @Test
        void createProjectRole_shouldReturnForbidden_whenUserHasOnlyOtherTaskdulePermissions() throws Exception {
            assertForbidden(request(),
                    TaskdulePermissions.PROJECT_READ,
                    TaskdulePermissions.PROJECT_CREATE,
                    TaskdulePermissions.PROJECT_JOIN_ALL,
                    TaskdulePermissions.DEFAULT_WORKFLOW_MANAGE);

            verifyNoInteractions(projectRoleService);
        }

        @Test
        void createProjectRole_shouldReturnUnauthorized_whenNotAuthenticated() throws Exception {
            assertUnauthorized(request());

            verifyNoInteractions(projectRoleService);
        }
    }

    @Nested
    class UpdateProjectRole {

        private MockHttpServletRequestBuilder request() {
            return put(ROLE_URL).contentType(MediaType.APPLICATION_JSON).content(BODY);
        }

        @Test
        void updateProjectRole_shouldSucceed_whenUserHasRoleManagePermission() throws Exception {
            performWithPermissions(request(), TaskdulePermissions.PROJECT_ROLE_MANAGE).andExpect(status().isOk());
        }

        @Test
        void updateProjectRole_shouldReturnForbidden_whenUserHasOnlyOtherTaskdulePermissions() throws Exception {
            assertForbidden(request(),
                    TaskdulePermissions.PROJECT_READ,
                    TaskdulePermissions.PROJECT_CREATE,
                    TaskdulePermissions.PROJECT_JOIN_ALL,
                    TaskdulePermissions.DEFAULT_WORKFLOW_MANAGE);

            verifyNoInteractions(projectRoleService);
        }

        @Test
        void updateProjectRole_shouldReturnUnauthorized_whenNotAuthenticated() throws Exception {
            assertUnauthorized(request());

            verifyNoInteractions(projectRoleService);
        }
    }

    @Nested
    class DeleteProjectRole {

        private MockHttpServletRequestBuilder request() {
            return delete(ROLE_URL);
        }

        @Test
        void deleteProjectRole_shouldSucceed_whenUserHasRoleManagePermission() throws Exception {
            performWithPermissions(request(), TaskdulePermissions.PROJECT_ROLE_MANAGE)
                    .andExpect(status().isNoContent());
        }

        @Test
        void deleteProjectRole_shouldReturnForbidden_whenUserHasOnlyOtherTaskdulePermissions() throws Exception {
            assertForbidden(request(),
                    TaskdulePermissions.PROJECT_READ,
                    TaskdulePermissions.PROJECT_CREATE,
                    TaskdulePermissions.PROJECT_JOIN_ALL,
                    TaskdulePermissions.DEFAULT_WORKFLOW_MANAGE);

            verifyNoInteractions(projectRoleService);
        }

        @Test
        void deleteProjectRole_shouldReturnUnauthorized_whenNotAuthenticated() throws Exception {
            assertUnauthorized(request());

            verifyNoInteractions(projectRoleService);
        }
    }
}
