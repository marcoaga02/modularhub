package com.marcoaga02.modularhub.core.api.controller;

import com.marcoaga02.modularhub.config.BaseApiIT;
import com.marcoaga02.modularhub.core.api.exception.CoreExceptionCodes;
import com.marcoaga02.modularhub.core.util.constant.CorePermissions;
import com.marcoaga02.modularhub.modules.taskflow.util.constant.TaskFlowPermissions;
import com.marcoaga02.modularhub.modules.usermanagement.util.constant.UserManagementPermissions;
import org.junit.jupiter.api.Test;

import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class PermissionApiIT extends BaseApiIT {

    private static final String PERMISSIONS = "/permissions";

    @Test
    void getPermissionCatalog_shouldGroupTheDeclaredPermissionsWithTheCoreFirst() throws Exception {
        mockMvc.perform(get(PERMISSIONS).with(jwtOf("role-manager", CorePermissions.ROLE_MANAGEMENT)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].namespace", contains(CorePermissions.NAMESPACE,
                        TaskFlowPermissions.NAMESPACE, UserManagementPermissions.NAMESPACE)))
                .andExpect(jsonPath("$[*].icon", contains("pi pi-server", "pi pi-objects-column", "pi pi-user")))
                .andExpect(jsonPath("$[0].permissions", contains(CorePermissions.ROLE_MANAGEMENT)))
                .andExpect(jsonPath("$[1].permissions", contains(
                        TaskFlowPermissions.PROJECT_READ,
                        TaskFlowPermissions.PROJECT_CREATE,
                        TaskFlowPermissions.PROJECT_UPDATE,
                        TaskFlowPermissions.PROJECT_DELETE)))
                .andExpect(jsonPath("$[2].permissions", contains(
                        UserManagementPermissions.USER_READ,
                        UserManagementPermissions.USER_CREATE,
                        UserManagementPermissions.USER_UPDATE,
                        UserManagementPermissions.USER_DELETE,
                        UserManagementPermissions.USER_ROLE_ASSIGNMENT,
                        UserManagementPermissions.USER_PASSWORD_RESET)));
    }

    @Test
    void getPermissionCatalog_shouldReturnForbidden_whenUserHasOnlyUserManagementPermissions() throws Exception {
        mockMvc.perform(get(PERMISSIONS).with(jwtOf("user-manager", UserManagementPermissions.USER_UPDATE)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value(CoreExceptionCodes.Access.DENIED));
    }
}
