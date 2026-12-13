package com.marcoaga02.modularhub.modules.usermanagement.security;

import com.marcoaga02.modularhub.core.util.constant.CorePermissions;
import com.marcoaga02.modularhub.core.util.constant.SecurityConstants;
import com.marcoaga02.modularhub.modules.usermanagement.util.constant.UserManagementPermissions;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import static org.assertj.core.api.Assertions.assertThat;

class UserPermissionsTest {

    private final UserPermissions userPermissions = new UserPermissions();

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Nested
    class CanReadUsers {

        @ParameterizedTest
        @ValueSource(strings = {
                UserManagementPermissions.USER_READ,
                UserManagementPermissions.USER_CREATE,
                UserManagementPermissions.USER_UPDATE,
                UserManagementPermissions.USER_DELETE,
                UserManagementPermissions.USER_ROLE_ASSIGNMENT,
                UserManagementPermissions.USER_PASSWORD_RESET
        })
        void canReadUsers_shouldReturnTrue_whenAuthenticationHasAnyUserManagementPermission(String permission) {
            authenticateWith(permission);

            assertThat(userPermissions.canReadUsers()).isTrue();
        }

        @Test
        void canReadUsers_shouldReturnFalse_whenAuthenticationHasNoUserManagementPermission() {
            authenticateWith(CorePermissions.ROLE_MANAGEMENT);

            assertThat(userPermissions.canReadUsers()).isFalse();
        }
    }

    @Nested
    class CanCreateUsers {

        @Test
        void canCreateUsers_shouldReturnTrue_whenAuthenticationHasCreatePermission() {
            authenticateWith(UserManagementPermissions.USER_CREATE);

            assertThat(userPermissions.canCreateUsers()).isTrue();
        }

        @Test
        void canCreateUsers_shouldReturnFalse_whenAuthenticationHasOnlyUpdatePermission() {
            authenticateWith(UserManagementPermissions.USER_UPDATE);

            assertThat(userPermissions.canCreateUsers()).isFalse();
        }
    }

    @Nested
    class CanUpdateUsers {

        @Test
        void canUpdateUsers_shouldReturnTrue_whenAuthenticationHasUpdatePermission() {
            authenticateWith(UserManagementPermissions.USER_UPDATE);

            assertThat(userPermissions.canUpdateUsers()).isTrue();
        }

        @Test
        void canUpdateUsers_shouldReturnFalse_whenAuthenticationHasOnlyCreatePermission() {
            authenticateWith(UserManagementPermissions.USER_CREATE);

            assertThat(userPermissions.canUpdateUsers()).isFalse();
        }
    }

    @Nested
    class CanDeleteUsers {

        @Test
        void canDeleteUsers_shouldReturnTrue_whenAuthenticationHasDeletePermission() {
            authenticateWith(UserManagementPermissions.USER_DELETE);

            assertThat(userPermissions.canDeleteUsers()).isTrue();
        }

        @Test
        void canDeleteUsers_shouldReturnFalse_whenAuthenticationHasOnlyUpdatePermission() {
            authenticateWith(UserManagementPermissions.USER_UPDATE);

            assertThat(userPermissions.canDeleteUsers()).isFalse();
        }
    }

    @Nested
    class CanAssignRoles {

        @Test
        void canAssignRoles_shouldReturnTrue_whenAuthenticationHasRoleAssignmentPermission() {
            authenticateWith(UserManagementPermissions.USER_ROLE_ASSIGNMENT);

            assertThat(userPermissions.canAssignRoles()).isTrue();
        }

        @Test
        void canAssignRoles_shouldReturnFalse_whenAuthenticationHasOnlyUpdatePermission() {
            authenticateWith(UserManagementPermissions.USER_UPDATE);

            assertThat(userPermissions.canAssignRoles()).isFalse();
        }
    }

    @Nested
    class CanResetPasswords {

        @Test
        void canResetPasswords_shouldReturnTrue_whenAuthenticationHasPasswordResetPermission() {
            authenticateWith(UserManagementPermissions.USER_PASSWORD_RESET);

            assertThat(userPermissions.canResetPasswords()).isTrue();
        }

        @Test
        void canResetPasswords_shouldReturnFalse_whenAuthenticationHasOnlyUpdatePermission() {
            authenticateWith(UserManagementPermissions.USER_UPDATE);

            assertThat(userPermissions.canResetPasswords()).isFalse();
        }
    }

    private static void authenticateWith(String permission) {
        SecurityContextHolder.getContext().setAuthentication(
                new TestingAuthenticationToken("user", "password", SecurityConstants.PERMISSION_PREFIX + permission));
    }

}
