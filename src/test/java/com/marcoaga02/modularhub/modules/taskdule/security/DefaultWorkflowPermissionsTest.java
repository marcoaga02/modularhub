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

class DefaultWorkflowPermissionsTest {

    private final DefaultWorkflowPermissions defaultWorkflowPermissions = new DefaultWorkflowPermissions();

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Nested
    class CanReadDefaultWorkflow {

        @ParameterizedTest
        @ValueSource(strings = {
                TaskdulePermissions.PROJECT_READ,
                TaskdulePermissions.PROJECT_CREATE,
                TaskdulePermissions.PROJECT_UPDATE,
                TaskdulePermissions.PROJECT_DELETE,
                TaskdulePermissions.PROJECT_WORKFLOW_MANAGE,
                TaskdulePermissions.DEFAULT_WORKFLOW_MANAGE
        })
        void canReadDefaultWorkflow_shouldReturnTrue_whenAuthenticationHasAnyTaskdulePermission(String permission) {
            authenticateWith(permission);

            assertThat(defaultWorkflowPermissions.canReadDefaultWorkflow()).isTrue();
        }

        @Test
        void canReadDefaultWorkflow_shouldReturnFalse_whenAuthenticationHasNoTaskdulePermission() {
            authenticateWith(UserManagementPermissions.USER_READ);

            assertThat(defaultWorkflowPermissions.canReadDefaultWorkflow()).isFalse();
        }
    }

    @Nested
    class CanManageDefaultWorkflow {

        @Test
        void canManageDefaultWorkflow_shouldReturnTrue_whenAuthenticationHasManagePermission() {
            authenticateWith(TaskdulePermissions.DEFAULT_WORKFLOW_MANAGE);

            assertThat(defaultWorkflowPermissions.canManageDefaultWorkflow()).isTrue();
        }

        @Test
        void canManageDefaultWorkflow_shouldReturnFalse_whenAuthenticationHasOnlyProjectWorkflowManagePermission() {
            authenticateWith(TaskdulePermissions.PROJECT_WORKFLOW_MANAGE);

            assertThat(defaultWorkflowPermissions.canManageDefaultWorkflow()).isFalse();
        }
    }

    private static void authenticateWith(String permission) {
        SecurityContextHolder.getContext().setAuthentication(
                new TestingAuthenticationToken("user", "password", SecurityConstants.PERMISSION_PREFIX + permission));
    }

}
