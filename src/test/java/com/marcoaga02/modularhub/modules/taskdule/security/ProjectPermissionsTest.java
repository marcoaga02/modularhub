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

class ProjectPermissionsTest {

    private final ProjectPermissions projectPermissions = new ProjectPermissions();

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Nested
    class CanAccessProjects {

        @ParameterizedTest
        @ValueSource(strings = {
                TaskdulePermissions.PROJECT_READ,
                TaskdulePermissions.PROJECT_CREATE,
                TaskdulePermissions.PROJECT_JOIN_ALL,
                TaskdulePermissions.PROJECT_ROLE_MANAGE,
                TaskdulePermissions.DEFAULT_WORKFLOW_MANAGE
        })
        void canAccessProjects_shouldReturnTrue_whenAuthenticationHasAnyTaskdulePermission(String permission) {
            authenticateWith(permission);

            assertThat(projectPermissions.canAccessProjects()).isTrue();
        }

        @Test
        void canAccessProjects_shouldReturnFalse_whenAuthenticationHasNoTaskdulePermission() {
            authenticateWith(UserManagementPermissions.USER_READ);

            assertThat(projectPermissions.canAccessProjects()).isFalse();
        }
    }

    @Nested
    class CanCreateProjects {

        @Test
        void canCreateProjects_shouldReturnTrue_whenAuthenticationHasCreatePermission() {
            authenticateWith(TaskdulePermissions.PROJECT_CREATE);

            assertThat(projectPermissions.canCreateProjects()).isTrue();
        }

        @Test
        void canCreateProjects_shouldReturnFalse_whenAuthenticationHasOnlyJoinAllPermission() {
            authenticateWith(TaskdulePermissions.PROJECT_JOIN_ALL);

            assertThat(projectPermissions.canCreateProjects()).isFalse();
        }
    }

    @Nested
    class CanJoinAllProjects {

        @Test
        void canJoinAllProjects_shouldReturnTrue_whenAuthenticationHasJoinAllPermission() {
            authenticateWith(TaskdulePermissions.PROJECT_JOIN_ALL);

            assertThat(projectPermissions.canJoinAllProjects()).isTrue();
        }

        @Test
        void canJoinAllProjects_shouldReturnFalse_whenAuthenticationHasOnlyCreatePermission() {
            authenticateWith(TaskdulePermissions.PROJECT_CREATE);

            assertThat(projectPermissions.canJoinAllProjects()).isFalse();
        }
    }

    private static void authenticateWith(String permission) {
        SecurityContextHolder.getContext().setAuthentication(
                new TestingAuthenticationToken("user", "password", SecurityConstants.PERMISSION_PREFIX + permission));
    }

}
