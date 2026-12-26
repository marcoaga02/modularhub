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

class TaskPermissionsTest {

    private final TaskPermissions taskPermissions = new TaskPermissions();

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Nested
    class CanReadTasks {

        @ParameterizedTest
        @ValueSource(strings = {
                TaskdulePermissions.PROJECT_READ,
                TaskdulePermissions.PROJECT_CREATE,
                TaskdulePermissions.PROJECT_UPDATE,
                TaskdulePermissions.PROJECT_DELETE,
                TaskdulePermissions.PROJECT_WORKFLOW_MANAGE,
                TaskdulePermissions.DEFAULT_WORKFLOW_MANAGE,
                TaskdulePermissions.TASK_CREATE
        })
        void canReadTasks_shouldReturnTrue_whenAuthenticationHasAnyTaskdulePermission(String permission) {
            authenticateWith(permission);

            assertThat(taskPermissions.canReadTasks()).isTrue();
        }

        @Test
        void canReadTasks_shouldReturnFalse_whenAuthenticationHasNoTaskdulePermission() {
            authenticateWith(UserManagementPermissions.USER_READ);

            assertThat(taskPermissions.canReadTasks()).isFalse();
        }
    }

    @Nested
    class CanCreateTasks {

        @Test
        void canCreateTasks_shouldReturnTrue_whenAuthenticationHasCreatePermission() {
            authenticateWith(TaskdulePermissions.TASK_CREATE);

            assertThat(taskPermissions.canCreateTasks()).isTrue();
        }

        @Test
        void canCreateTasks_shouldReturnFalse_whenAuthenticationHasOnlyProjectReadPermission() {
            authenticateWith(TaskdulePermissions.PROJECT_READ);

            assertThat(taskPermissions.canCreateTasks()).isFalse();
        }
    }

    private static void authenticateWith(String permission) {
        SecurityContextHolder.getContext().setAuthentication(
                new TestingAuthenticationToken("user", "password", SecurityConstants.PERMISSION_PREFIX + permission));
    }

}
