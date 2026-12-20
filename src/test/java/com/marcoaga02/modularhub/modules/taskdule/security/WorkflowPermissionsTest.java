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

class WorkflowPermissionsTest {

    private final WorkflowPermissions workflowPermissions = new WorkflowPermissions();

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Nested
    class CanReadWorkflow {

        @ParameterizedTest
        @ValueSource(strings = {
                TaskdulePermissions.PROJECT_READ,
                TaskdulePermissions.PROJECT_CREATE,
                TaskdulePermissions.PROJECT_UPDATE,
                TaskdulePermissions.PROJECT_DELETE,
                TaskdulePermissions.PROJECT_WORKFLOW_MANAGE,
                TaskdulePermissions.DEFAULT_WORKFLOW_MANAGE
        })
        void canReadWorkflow_shouldReturnTrue_whenAuthenticationHasAnyTaskdulePermission(String permission) {
            authenticateWith(permission);

            assertThat(workflowPermissions.canReadWorkflow()).isTrue();
        }

        @Test
        void canReadWorkflow_shouldReturnFalse_whenAuthenticationHasNoTaskdulePermission() {
            authenticateWith(UserManagementPermissions.USER_READ);

            assertThat(workflowPermissions.canReadWorkflow()).isFalse();
        }
    }

    @Nested
    class CanManageWorkflow {

        @Test
        void canManageWorkflow_shouldReturnTrue_whenAuthenticationHasManagePermission() {
            authenticateWith(TaskdulePermissions.PROJECT_WORKFLOW_MANAGE);

            assertThat(workflowPermissions.canManageWorkflow()).isTrue();
        }

        @Test
        void canManageWorkflow_shouldReturnFalse_whenAuthenticationHasOnlyProjectUpdatePermission() {
            authenticateWith(TaskdulePermissions.PROJECT_UPDATE);

            assertThat(workflowPermissions.canManageWorkflow()).isFalse();
        }
    }

    private static void authenticateWith(String permission) {
        SecurityContextHolder.getContext().setAuthentication(
                new TestingAuthenticationToken("user", "password", SecurityConstants.PERMISSION_PREFIX + permission));
    }

}
