package com.marcoaga02.modularhub.modules.usermanagement.api.controller;

import com.marcoaga02.modularhub.config.BaseApiIT;
import com.marcoaga02.modularhub.core.domain.repository.RoleRepository;
import com.marcoaga02.modularhub.core.util.constant.CorePermissions;
import com.marcoaga02.modularhub.core.util.constant.SecurityConstants;
import com.marcoaga02.modularhub.modules.usermanagement.util.constant.UserManagementPermissions;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static com.marcoaga02.modularhub.fixture.UserFixtures.role;
import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class RoleApiIT extends BaseApiIT {

    @Autowired
    private RoleRepository roleRepository;

    @AfterEach
    void cleanUp() {
        roleRepository.deleteAll(roleRepository.findAll().stream().filter(r -> !r.isSystem()).toList());
    }

    @Test
    void getAllRoles_shouldListTheSystemRolesFirstThenTheCustomRoles() throws Exception {
        roleRepository.save(role("custom", UserManagementPermissions.USER_MANAGEMENT));

        mockMvc.perform(get("/roles").with(jwtOf("manager-identity", UserManagementPermissions.USER_MANAGEMENT)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(4))
                .andExpect(jsonPath("$[*].name", contains(systemName(SecurityConstants.ADMIN_ROLE_CODE),
                        systemName(CorePermissions.NAMESPACE), systemName(UserManagementPermissions.NAMESPACE), "custom")))
                .andExpect(jsonPath("$[*].system", contains(true, true, true, false)));
    }

    private static String systemName(String code) {
        return SecurityConstants.SYSTEM_ROLE_NAME_PREFIX + code;
    }
}
