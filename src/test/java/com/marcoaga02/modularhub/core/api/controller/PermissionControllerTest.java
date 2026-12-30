package com.marcoaga02.modularhub.core.api.controller;

import com.marcoaga02.modularhub.config.BaseControllerTest;
import com.marcoaga02.modularhub.core.api.dto.PermissionGroupDTO;
import com.marcoaga02.modularhub.core.security.RolePermissions;
import com.marcoaga02.modularhub.core.util.constant.CorePermissions;
import org.junit.jupiter.api.Test;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.List;

import static org.hamcrest.Matchers.contains;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(PermissionController.class)
@Import(RolePermissions.class)
class PermissionControllerTest extends BaseControllerTest {

    private static final String PERMISSIONS = "/permissions";

    @Test
    void getPermissionCatalog_shouldReturnOkWithTheGroupsInTheServiceOrder() throws Exception {
        when(permissionService.getPermissionCatalog()).thenReturn(List.of(
                new PermissionGroupDTO().namespace(CorePermissions.NAMESPACE).permissions(List.of(CorePermissions.ROLE_MANAGEMENT)),
                new PermissionGroupDTO().namespace("USER_MANAGEMENT").permissions(List.of("USER_MANAGEMENT:USER_READ", "USER_MANAGEMENT:USER_CREATE"))));

        perform(get(PERMISSIONS))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$[*].namespace", contains(CorePermissions.NAMESPACE, "USER_MANAGEMENT")))
                .andExpect(jsonPath("$[0].permissions", contains(CorePermissions.ROLE_MANAGEMENT)))
                .andExpect(jsonPath("$[1].permissions", contains("USER_MANAGEMENT:USER_READ", "USER_MANAGEMENT:USER_CREATE")));

        verify(permissionService).getPermissionCatalog();
    }

    @Test
    void getPermissionCatalog_shouldReturnOkWithEmptyList_whenThereAreNoPermissions() throws Exception {
        when(permissionService.getPermissionCatalog()).thenReturn(List.of());

        perform(get(PERMISSIONS))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    private ResultActions perform(MockHttpServletRequestBuilder request) throws Exception {
        return performWithPermissions(request, CorePermissions.ROLE_MANAGEMENT);
    }
}
