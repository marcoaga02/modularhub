package com.marcoaga02.modularhub.modules.taskflow.security;

import com.marcoaga02.modularhub.core.util.constant.SecurityConstants;
import com.marcoaga02.modularhub.modules.taskflow.util.constant.TaskFlowPermissions;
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
    class CanReadProjects {

        @ParameterizedTest
        @ValueSource(strings = {
                TaskFlowPermissions.PROJECT_READ,
                TaskFlowPermissions.PROJECT_CREATE,
                TaskFlowPermissions.PROJECT_UPDATE,
                TaskFlowPermissions.PROJECT_DELETE
        })
        void canReadProjects_shouldReturnTrue_whenAuthenticationHasAnyTaskFlowPermission(String permission) {
            authenticateWith(permission);

            assertThat(projectPermissions.canReadProjects()).isTrue();
        }

        @Test
        void canReadProjects_shouldReturnFalse_whenAuthenticationHasNoTaskFlowPermission() {
            authenticateWith(UserManagementPermissions.USER_READ);

            assertThat(projectPermissions.canReadProjects()).isFalse();
        }
    }

    @Nested
    class CanCreateProjects {

        @Test
        void canCreateProjects_shouldReturnTrue_whenAuthenticationHasCreatePermission() {
            authenticateWith(TaskFlowPermissions.PROJECT_CREATE);

            assertThat(projectPermissions.canCreateProjects()).isTrue();
        }

        @Test
        void canCreateProjects_shouldReturnFalse_whenAuthenticationHasOnlyUpdatePermission() {
            authenticateWith(TaskFlowPermissions.PROJECT_UPDATE);

            assertThat(projectPermissions.canCreateProjects()).isFalse();
        }
    }

    @Nested
    class CanUpdateProjects {

        @Test
        void canUpdateProjects_shouldReturnTrue_whenAuthenticationHasUpdatePermission() {
            authenticateWith(TaskFlowPermissions.PROJECT_UPDATE);

            assertThat(projectPermissions.canUpdateProjects()).isTrue();
        }

        @Test
        void canUpdateProjects_shouldReturnFalse_whenAuthenticationHasOnlyCreatePermission() {
            authenticateWith(TaskFlowPermissions.PROJECT_CREATE);

            assertThat(projectPermissions.canUpdateProjects()).isFalse();
        }
    }

    @Nested
    class CanDeleteProjects {

        @Test
        void canDeleteProjects_shouldReturnTrue_whenAuthenticationHasDeletePermission() {
            authenticateWith(TaskFlowPermissions.PROJECT_DELETE);

            assertThat(projectPermissions.canDeleteProjects()).isTrue();
        }

        @Test
        void canDeleteProjects_shouldReturnFalse_whenAuthenticationHasOnlyUpdatePermission() {
            authenticateWith(TaskFlowPermissions.PROJECT_UPDATE);

            assertThat(projectPermissions.canDeleteProjects()).isFalse();
        }
    }

    private static void authenticateWith(String permission) {
        SecurityContextHolder.getContext().setAuthentication(
                new TestingAuthenticationToken("user", "password", SecurityConstants.PERMISSION_PREFIX + permission));
    }

}
