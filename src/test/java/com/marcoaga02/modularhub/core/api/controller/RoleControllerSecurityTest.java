package com.marcoaga02.modularhub.core.api.controller;

import com.marcoaga02.modularhub.config.BaseControllerSecurityTest;
import com.marcoaga02.modularhub.core.domain.service.RoleService;
import com.marcoaga02.modularhub.core.security.RolePermissions;
import com.marcoaga02.modularhub.core.util.constant.CorePermissions;
import com.marcoaga02.modularhub.modules.usermanagement.util.constant.UserManagementPermissions;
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

@WebMvcTest(RoleController.class)
@Import(RolePermissions.class)
class RoleControllerSecurityTest extends BaseControllerSecurityTest {

    private static final String ROLE_URL = "/roles/role-uuid";

    private static final String CREATE_BODY = """
            {
                "namespace": "USER_MANAGEMENT",
                "translations": [
                    {"language": "en", "name": "Operators", "description": "Day to day operators"},
                    {"language": "it", "name": "Operatori", "description": "Operatori quotidiani"}
                ],
                "permissions": ["USER_MANAGEMENT:USER_READ"]
            }
            """;

    private static final String UPDATE_BODY = """
            {
                "translations": [
                    {"language": "en", "name": "Operators", "description": "Day to day operators"},
                    {"language": "it", "name": "Operatori", "description": "Operatori quotidiani"}
                ],
                "permissions": ["USER_MANAGEMENT"]
            }
            """;

    @MockitoBean
    private RoleService roleService;

    @Nested
    class GetAllRoles {

        private MockHttpServletRequestBuilder request() {
            return get("/roles");
        }

        @Test
        void getAllRoles_shouldReturnOk_whenUserHasRoleManagementPermission() throws Exception {
            performWithPermissions(request(), CorePermissions.ROLE_MANAGEMENT).andExpect(status().isOk());
        }

        @Test
        void getAllRoles_shouldReturnForbidden_whenUserHasOnlyUserManagementPermission() throws Exception {
            assertForbidden(request(), UserManagementPermissions.USER_UPDATE);

            verifyNoInteractions(roleService);
        }

        @Test
        void getAllRoles_shouldReturnUnauthorized_whenNotAuthenticated() throws Exception {
            assertUnauthorized(request());

            verifyNoInteractions(roleService);
        }
    }

    @Nested
    class GetRoleByUuid {

        private MockHttpServletRequestBuilder request() {
            return get(ROLE_URL);
        }

        @Test
        void getRoleByUuid_shouldReturnOk_whenUserHasRoleManagementPermission() throws Exception {
            performWithPermissions(request(), CorePermissions.ROLE_MANAGEMENT).andExpect(status().isOk());
        }

        @Test
        void getRoleByUuid_shouldReturnForbidden_whenUserLacksRoleManagementPermission() throws Exception {
            assertForbidden(request(), OTHER_PERMISSION);

            verifyNoInteractions(roleService);
        }

        @Test
        void getRoleByUuid_shouldReturnUnauthorized_whenNotAuthenticated() throws Exception {
            assertUnauthorized(request());

            verifyNoInteractions(roleService);
        }
    }

    @Nested
    class CreateRole {

        private MockHttpServletRequestBuilder request() {
            return post("/roles").contentType(MediaType.APPLICATION_JSON).content(CREATE_BODY);
        }

        @Test
        void createRole_shouldReturnCreated_whenUserHasRoleManagementPermission() throws Exception {
            performWithPermissions(request(), CorePermissions.ROLE_MANAGEMENT).andExpect(status().isCreated());
        }

        @Test
        void createRole_shouldReturnForbidden_whenUserLacksRoleManagementPermission() throws Exception {
            assertForbidden(request(), OTHER_PERMISSION);

            verifyNoInteractions(roleService);
        }

        @Test
        void createRole_shouldReturnUnauthorized_whenNotAuthenticated() throws Exception {
            assertUnauthorized(request());

            verifyNoInteractions(roleService);
        }
    }

    @Nested
    class UpdateRole {

        private MockHttpServletRequestBuilder request() {
            return put(ROLE_URL).contentType(MediaType.APPLICATION_JSON).content(UPDATE_BODY);
        }

        @Test
        void updateRole_shouldReturnOk_whenUserHasRoleManagementPermission() throws Exception {
            performWithPermissions(request(), CorePermissions.ROLE_MANAGEMENT).andExpect(status().isOk());
        }

        @Test
        void updateRole_shouldReturnForbidden_whenUserLacksRoleManagementPermission() throws Exception {
            assertForbidden(request(), OTHER_PERMISSION);

            verifyNoInteractions(roleService);
        }

        @Test
        void updateRole_shouldReturnUnauthorized_whenNotAuthenticated() throws Exception {
            assertUnauthorized(request());

            verifyNoInteractions(roleService);
        }
    }

    @Nested
    class DeleteRoleByUuid {

        private MockHttpServletRequestBuilder request() {
            return delete(ROLE_URL);
        }

        @Test
        void deleteRoleByUuid_shouldReturnNoContent_whenUserHasRoleManagementPermission() throws Exception {
            performWithPermissions(request(), CorePermissions.ROLE_MANAGEMENT).andExpect(status().isNoContent());
        }

        @Test
        void deleteRoleByUuid_shouldReturnForbidden_whenUserLacksRoleManagementPermission() throws Exception {
            assertForbidden(request(), OTHER_PERMISSION);

            verifyNoInteractions(roleService);
        }

        @Test
        void deleteRoleByUuid_shouldReturnUnauthorized_whenNotAuthenticated() throws Exception {
            assertUnauthorized(request());

            verifyNoInteractions(roleService);
        }
    }
}
