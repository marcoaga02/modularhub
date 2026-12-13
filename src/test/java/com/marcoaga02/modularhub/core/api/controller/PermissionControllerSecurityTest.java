package com.marcoaga02.modularhub.core.api.controller;

import com.marcoaga02.modularhub.config.BaseControllerSecurityTest;
import com.marcoaga02.modularhub.core.security.RolePermissions;
import com.marcoaga02.modularhub.core.util.constant.CorePermissions;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.List;

import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(PermissionController.class)
@Import(RolePermissions.class)
class PermissionControllerSecurityTest extends BaseControllerSecurityTest {

    @Nested
    class GetPermissionCatalog {

        private MockHttpServletRequestBuilder request() {
            return get("/permissions");
        }

        @Test
        void getPermissionCatalog_shouldReturnOk_whenUserHasRoleManagementPermission() throws Exception {
            when(permissionService.getPermissionCatalog()).thenReturn(List.of());

            performWithPermissions(request(), CorePermissions.ROLE_MANAGEMENT).andExpect(status().isOk());
        }

        @Test
        void getPermissionCatalog_shouldReturnForbidden_whenUserLacksRoleManagementPermission() throws Exception {
            assertForbidden(request(), OTHER_PERMISSION);

            verify(permissionService, never()).getPermissionCatalog();
        }

        @Test
        void getPermissionCatalog_shouldReturnUnauthorized_whenNotAuthenticated() throws Exception {
            assertUnauthorized(request());

            verify(permissionService, never()).getPermissionCatalog();
        }
    }
}
