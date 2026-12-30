package com.marcoaga02.modularhub.modules.taskdule.security;

import com.marcoaga02.modularhub.core.util.constant.SecurityConstants;
import com.marcoaga02.modularhub.modules.taskdule.util.constant.TaskdulePermissions;
import com.marcoaga02.modularhub.modules.usermanagement.util.constant.UserManagementPermissions;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import static org.assertj.core.api.Assertions.assertThat;

class ProjectRolePermissionsTest {

    private final ProjectRolePermissions projectRolePermissions = new ProjectRolePermissions();

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Nested
    class CanReadProjectRoles {

        @ParameterizedTest
        @ValueSource(strings = {
                TaskdulePermissions.PROJECT_READ,
                TaskdulePermissions.PROJECT_CREATE,
                TaskdulePermissions.PROJECT_JOIN_ALL,
                TaskdulePermissions.PROJECT_ROLE_MANAGE,
                TaskdulePermissions.DEFAULT_WORKFLOW_MANAGE
        })
        void canReadProjectRoles_shouldReturnTrue_whenAuthenticationHasAnyTaskdulePermission(String permission) {
            authenticateWith(permission);

            assertThat(projectRolePermissions.canReadProjectRoles()).isTrue();
        }

        @Test
        void canReadProjectRoles_shouldReturnFalse_whenAuthenticationHasNoTaskdulePermission() {
            authenticateWith(UserManagementPermissions.USER_READ);

            assertThat(projectRolePermissions.canReadProjectRoles()).isFalse();
        }
    }

    @Nested
    class CanManageProjectRoles {

        @Test
        void canManageProjectRoles_shouldReturnTrue_whenAuthenticationHasManagePermission() {
            authenticateWith(TaskdulePermissions.PROJECT_ROLE_MANAGE);

            assertThat(projectRolePermissions.canManageProjectRoles()).isTrue();
        }

        @Test
        void canManageProjectRoles_shouldReturnFalse_whenAuthenticationHasOnlyJoinAllPermission() {
            authenticateWith(TaskdulePermissions.PROJECT_JOIN_ALL);

            assertThat(projectRolePermissions.canManageProjectRoles()).isFalse();
        }
    }

    private static void authenticateWith(String permission) {
        SecurityContextHolder.getContext().setAuthentication(
                new TestingAuthenticationToken("user", "password", SecurityConstants.PERMISSION_PREFIX + permission));
    }

}
