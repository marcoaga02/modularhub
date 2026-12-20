package com.marcoaga02.modularhub.modules.usermanagement.api.controller;

import com.marcoaga02.modularhub.config.BaseControllerSecurityTest;
import com.marcoaga02.modularhub.core.domain.service.RoleService;
import com.marcoaga02.modularhub.modules.usermanagement.domain.service.UserService;
import com.marcoaga02.modularhub.modules.usermanagement.security.UserPermissions;
import com.marcoaga02.modularhub.modules.usermanagement.util.constant.UserManagementPermissions;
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

@WebMvcTest(UserController.class)
@Import(UserPermissions.class)
class UserControllerSecurityTest extends BaseControllerSecurityTest {

    private static final String USER_URL = "/user-management/users/user-uuid";

    private static final String UPDATE_BODY = """
            {
                "firstname": "Mario",
                "lastname": "Rossi",
                "gender": "M",
                "language": "en",
                "taxIdNumber": "TAXID01",
                "email": "mario@mock.it",
                "username": "mario",
                "enabled": true
            }
            """;

    private static final String CREATE_BODY = """
            {
                "firstname": "Mario",
                "lastname": "Rossi",
                "gender": "M",
                "language": "en",
                "taxIdNumber": "TAXID01",
                "email": "mario@mock.it",
                "username": "mario",
                "password": "password",
                "enabled": true
            }
            """;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private RoleService roleService;

    @Nested
    class GetAllUsers {

        private MockHttpServletRequestBuilder request() {
            return get("/user-management/users");
        }

        @Test
        void getAllUsers_shouldReturnOk_whenUserHasReadPermission() throws Exception {
            when(userService.getAllUsers(any(), any())).thenReturn(Page.empty());

            performWithPermissions(request(), UserManagementPermissions.USER_READ).andExpect(status().isOk());
        }

        @ParameterizedTest
        @ValueSource(strings = {
                UserManagementPermissions.USER_CREATE,
                UserManagementPermissions.USER_UPDATE,
                UserManagementPermissions.USER_DELETE,
                UserManagementPermissions.USER_ROLE_ASSIGNMENT,
                UserManagementPermissions.USER_PASSWORD_RESET
        })
        void getAllUsers_shouldReturnOk_whenUserHasAnyOtherUserManagementPermission(String permission) throws Exception {
            when(userService.getAllUsers(any(), any())).thenReturn(Page.empty());

            performWithPermissions(request(), permission).andExpect(status().isOk());
        }

        @Test
        void getAllUsers_shouldReturnForbidden_whenUserHasNoUserManagementPermission() throws Exception {
            assertForbidden(request(), OTHER_PERMISSION);

            verifyNoInteractions(userService);
        }

        @Test
        void getAllUsers_shouldReturnUnauthorized_whenNotAuthenticated() throws Exception {
            assertUnauthorized(request());

            verifyNoInteractions(userService);
        }
    }

    @Nested
    class GetUserByUuid {

        private MockHttpServletRequestBuilder request() {
            return get(USER_URL);
        }

        @Test
        void getUserByUuid_shouldReturnOk_whenUserHasReadPermission() throws Exception {
            performWithPermissions(request(), UserManagementPermissions.USER_READ).andExpect(status().isOk());
        }

        @ParameterizedTest
        @ValueSource(strings = {
                UserManagementPermissions.USER_CREATE,
                UserManagementPermissions.USER_UPDATE,
                UserManagementPermissions.USER_DELETE,
                UserManagementPermissions.USER_ROLE_ASSIGNMENT,
                UserManagementPermissions.USER_PASSWORD_RESET
        })
        void getUserByUuid_shouldReturnOk_whenUserHasAnyOtherUserManagementPermission(String permission) throws Exception {
            performWithPermissions(request(), permission).andExpect(status().isOk());
        }

        @Test
        void getUserByUuid_shouldReturnForbidden_whenUserHasNoUserManagementPermission() throws Exception {
            assertForbidden(request(), OTHER_PERMISSION);

            verifyNoInteractions(userService);
        }

        @Test
        void getUserByUuid_shouldReturnUnauthorized_whenNotAuthenticated() throws Exception {
            assertUnauthorized(request());

            verifyNoInteractions(userService);
        }
    }

    @Nested
    class CreateUser {

        private MockHttpServletRequestBuilder request() {
            return post("/user-management/users")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(CREATE_BODY);
        }

        @Test
        void createUser_shouldReturnCreated_whenUserHasCreatePermission() throws Exception {
            performWithPermissions(request(), UserManagementPermissions.USER_CREATE).andExpect(status().isCreated());
        }

        @Test
        void createUser_shouldReturnForbidden_whenUserHasOnlyOtherUserManagementPermissions() throws Exception {
            assertForbidden(request(),
                    UserManagementPermissions.USER_READ,
                    UserManagementPermissions.USER_UPDATE,
                    UserManagementPermissions.USER_DELETE,
                    UserManagementPermissions.USER_ROLE_ASSIGNMENT,
                    UserManagementPermissions.USER_PASSWORD_RESET);

            verifyNoInteractions(userService);
        }

        @Test
        void createUser_shouldReturnUnauthorized_whenNotAuthenticated() throws Exception {
            assertUnauthorized(request());

            verifyNoInteractions(userService);
        }
    }

    @Nested
    class UpdateUser {

        private MockHttpServletRequestBuilder request() {
            return put(USER_URL)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(UPDATE_BODY);
        }

        @Test
        void updateUser_shouldReturnOk_whenUserHasUpdatePermission() throws Exception {
            performWithPermissions(request(), UserManagementPermissions.USER_UPDATE).andExpect(status().isOk());
        }

        @Test
        void updateUser_shouldReturnForbidden_whenUserHasOnlyOtherUserManagementPermissions() throws Exception {
            assertForbidden(request(),
                    UserManagementPermissions.USER_READ,
                    UserManagementPermissions.USER_CREATE,
                    UserManagementPermissions.USER_DELETE,
                    UserManagementPermissions.USER_ROLE_ASSIGNMENT,
                    UserManagementPermissions.USER_PASSWORD_RESET);

            verifyNoInteractions(userService);
        }

        @Test
        void updateUser_shouldReturnUnauthorized_whenNotAuthenticated() throws Exception {
            assertUnauthorized(request());

            verifyNoInteractions(userService);
        }
    }

    @Nested
    class DeleteUserByUuid {

        private MockHttpServletRequestBuilder request() {
            return delete(USER_URL);
        }

        @Test
        void deleteUserByUuid_shouldReturnNoContent_whenUserHasDeletePermission() throws Exception {
            performWithPermissions(request(), UserManagementPermissions.USER_DELETE).andExpect(status().isNoContent());
        }

        @Test
        void deleteUserByUuid_shouldReturnForbidden_whenUserHasOnlyOtherUserManagementPermissions() throws Exception {
            assertForbidden(request(),
                    UserManagementPermissions.USER_READ,
                    UserManagementPermissions.USER_CREATE,
                    UserManagementPermissions.USER_UPDATE,
                    UserManagementPermissions.USER_ROLE_ASSIGNMENT,
                    UserManagementPermissions.USER_PASSWORD_RESET);

            verifyNoInteractions(userService);
        }

        @Test
        void deleteUserByUuid_shouldReturnUnauthorized_whenNotAuthenticated() throws Exception {
            assertUnauthorized(request());

            verifyNoInteractions(userService);
        }
    }

    @Nested
    class UpdateUserRoles {

        private MockHttpServletRequestBuilder request() {
            return put(USER_URL + "/roles")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""
                            { "roleIds": [] }
                            """);
        }

        @Test
        void updateUserRoles_shouldReturnOk_whenUserHasRoleAssignmentPermission() throws Exception {
            performWithPermissions(request(), UserManagementPermissions.USER_ROLE_ASSIGNMENT).andExpect(status().isOk());
        }

        @Test
        void updateUserRoles_shouldReturnForbidden_whenUserHasOnlyOtherUserManagementPermissions() throws Exception {
            assertForbidden(request(),
                    UserManagementPermissions.USER_READ,
                    UserManagementPermissions.USER_CREATE,
                    UserManagementPermissions.USER_UPDATE,
                    UserManagementPermissions.USER_DELETE,
                    UserManagementPermissions.USER_PASSWORD_RESET);

            verifyNoInteractions(userService);
        }

        @Test
        void updateUserRoles_shouldReturnUnauthorized_whenNotAuthenticated() throws Exception {
            assertUnauthorized(request());

            verifyNoInteractions(userService);
        }
    }

    @Nested
    class GetAssignableRoles {

        private MockHttpServletRequestBuilder request() {
            return get("/user-management/users/assignable-roles");
        }

        @Test
        void getAssignableRoles_shouldReturnOk_whenUserHasRoleAssignmentPermission() throws Exception {
            performWithPermissions(request(), UserManagementPermissions.USER_ROLE_ASSIGNMENT).andExpect(status().isOk());
        }

        @Test
        void getAssignableRoles_shouldReturnForbidden_whenUserHasOnlyOtherUserManagementPermissions() throws Exception {
            assertForbidden(request(),
                    UserManagementPermissions.USER_READ,
                    UserManagementPermissions.USER_CREATE,
                    UserManagementPermissions.USER_UPDATE,
                    UserManagementPermissions.USER_DELETE,
                    UserManagementPermissions.USER_PASSWORD_RESET);

            verifyNoInteractions(roleService);
        }

        @Test
        void getAssignableRoles_shouldReturnUnauthorized_whenNotAuthenticated() throws Exception {
            assertUnauthorized(request());

            verifyNoInteractions(roleService);
        }
    }

    @Nested
    class ResetPassword {

        private MockHttpServletRequestBuilder request() {
            return post(USER_URL + "/reset-password");
        }

        @Test
        void resetPassword_shouldReturnNoContent_whenUserHasPasswordResetPermission() throws Exception {
            performWithPermissions(request(), UserManagementPermissions.USER_PASSWORD_RESET).andExpect(status().isNoContent());
        }

        @Test
        void resetPassword_shouldReturnForbidden_whenUserHasOnlyOtherUserManagementPermissions() throws Exception {
            assertForbidden(request(),
                    UserManagementPermissions.USER_READ,
                    UserManagementPermissions.USER_CREATE,
                    UserManagementPermissions.USER_UPDATE,
                    UserManagementPermissions.USER_DELETE,
                    UserManagementPermissions.USER_ROLE_ASSIGNMENT);

            verifyNoInteractions(userService);
        }

        @Test
        void resetPassword_shouldReturnUnauthorized_whenNotAuthenticated() throws Exception {
            assertUnauthorized(request());

            verifyNoInteractions(userService);
        }
    }
}
