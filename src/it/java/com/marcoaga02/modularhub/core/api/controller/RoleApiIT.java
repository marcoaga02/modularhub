package com.marcoaga02.modularhub.core.api.controller;

import com.marcoaga02.modularhub.config.BaseApiIT;
import com.marcoaga02.modularhub.core.api.exception.CoreExceptionCodes;
import com.marcoaga02.modularhub.core.config.PermissionAuthoritiesConverter;
import com.marcoaga02.modularhub.core.domain.model.Language;
import com.marcoaga02.modularhub.core.domain.model.Role;
import com.marcoaga02.modularhub.core.domain.model.User;
import com.marcoaga02.modularhub.core.domain.repository.RoleRepository;
import com.marcoaga02.modularhub.core.domain.repository.UserRepository;
import com.marcoaga02.modularhub.core.util.constant.CorePermissions;
import com.marcoaga02.modularhub.core.util.constant.SecurityConstants;
import com.marcoaga02.modularhub.modules.usermanagement.util.constant.UserManagementPermissions;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import static com.marcoaga02.modularhub.fixture.UserFixtures.role;
import static com.marcoaga02.modularhub.fixture.UserFixtures.user;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasItems;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class RoleApiIT extends BaseApiIT {

    private static final String ROLES = "/roles";
    private static final String ROLE = "/roles/{uuid}";
    private static final String MANAGER_IDENTITY = "role-manager";
    private static final String OPERATORS = "Operators";

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PermissionAuthoritiesConverter permissionAuthoritiesConverter;

    @AfterEach
    void cleanUp() {
        userRepository.deleteAll();
        roleRepository.deleteAll(roleRepository.findAll().stream().filter(role -> !role.isSystem()).toList());
    }

    @Nested
    class Security {

        @Test
        void roles_shouldReturnOk_whenPermissionComesFromTheCoreSystemRoleStoredInDatabase() throws Exception {
            User coreManager = userWithSystemRole("core-manager", CorePermissions.NAMESPACE);

            mockMvc.perform(get(ROLES).with(withPermissionsFromDatabase(coreManager)))
                    .andExpect(status().isOk());
        }

        @Test
        void roles_shouldReturnForbidden_whenUserHasOnlyTheUserManagementSystemRole() throws Exception {
            User userManager = userWithSystemRole("user-manager", UserManagementPermissions.NAMESPACE);

            mockMvc.perform(get(ROLES).with(withPermissionsFromDatabase(userManager)))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.errorCode").value(CoreExceptionCodes.Access.DENIED));
        }

        private User userWithSystemRole(String key, String code) {
            User user = user(key, Language.IT);
            user.getRoles().add(roleRepository.findByCode(code).orElseThrow());
            return userRepository.save(user);
        }

        private RequestPostProcessor withPermissionsFromDatabase(User user) {
            return SecurityMockMvcRequestPostProcessors.jwt()
                    .jwt(jwt -> jwt.subject(user.getIdentityId()))
                    .authorities(permissionAuthoritiesConverter);
        }
    }

    @Nested
    class GetAllRoles {

        @Test
        void getAllRoles_shouldListTheSystemRolesFirstThenTheCustomRoles() throws Exception {
            roleRepository.save(role("zeta", UserManagementPermissions.USER_MANAGEMENT));
            roleRepository.save(role("Alpha", CorePermissions.ROLE_MANAGEMENT));

            mockMvc.perform(get(ROLES).with(asRoleManager()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[*].name", contains(systemName(SecurityConstants.ADMIN_ROLE_CODE),
                            systemName(CorePermissions.NAMESPACE), systemName(UserManagementPermissions.NAMESPACE),
                            "Alpha", "zeta")))
                    .andExpect(jsonPath("$[*].system", contains(true, true, true, false, false)));
        }

        @Test
        void getAllRoles_shouldComputeThePermissionsOfTheSystemRolesFromTheProviders() throws Exception {
            mockMvc.perform(get(ROLES).with(asRoleManager()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].permissions", hasItems(CorePermissions.ROLE_MANAGEMENT,
                            UserManagementPermissions.USER_MANAGEMENT)))
                    .andExpect(jsonPath("$[1].permissions", contains(CorePermissions.ROLE_MANAGEMENT)))
                    .andExpect(jsonPath("$[2].permissions", contains(UserManagementPermissions.USER_MANAGEMENT)));
        }
    }

    @Nested
    class GetRoleByUuid {

        @Test
        void getRoleByUuid_shouldReturnTheCustomRoleWithItsStoredPermissions() throws Exception {
            Role operators = roleRepository.save(role(OPERATORS, UserManagementPermissions.USER_MANAGEMENT));

            mockMvc.perform(get(ROLE, operators.getUuid()).with(asRoleManager()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(operators.getUuid()))
                    .andExpect(jsonPath("$.name").value(OPERATORS))
                    .andExpect(jsonPath("$.description").value("description-" + OPERATORS))
                    .andExpect(jsonPath("$.system").value(false))
                    .andExpect(jsonPath("$.permissions", contains(UserManagementPermissions.USER_MANAGEMENT)));
        }

        @Test
        void getRoleByUuid_shouldReturnNotFound_whenRoleDoesNotExist() throws Exception {
            mockMvc.perform(get(ROLE, "unknown").with(asRoleManager()))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.errorCode").value(CoreExceptionCodes.Model.Role.NOT_FOUND));
        }
    }

    @Nested
    class CreateRole {

        @Test
        void createRole_shouldPersistTheRoleWithTheStrippedName() throws Exception {
            mockMvc.perform(json(post(ROLES), body("  " + OPERATORS + " ", CorePermissions.ROLE_MANAGEMENT,
                            UserManagementPermissions.USER_MANAGEMENT)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.name").value(OPERATORS))
                    .andExpect(jsonPath("$.system").value(false));

            Role saved = roleRepository.findByNameIgnoreCase(OPERATORS).orElseThrow();
            assertThat(saved.isSystem()).isFalse();
            assertThat(saved.getPermissions())
                    .containsExactlyInAnyOrder(CorePermissions.ROLE_MANAGEMENT, UserManagementPermissions.USER_MANAGEMENT);
        }

        @Test
        void createRole_shouldReturnConflict_whenAnotherRoleHasTheSameNameIgnoringCase() throws Exception {
            roleRepository.save(role(OPERATORS));

            mockMvc.perform(json(post(ROLES), body(OPERATORS.toUpperCase(), UserManagementPermissions.USER_MANAGEMENT)))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.errorCode").value(CoreExceptionCodes.Model.Role.ALREADY_EXISTS));
        }

        @Test
        void createRole_shouldReturnBadRequest_whenNameUsesTheSystemPrefix() throws Exception {
            mockMvc.perform(json(post(ROLES), body("system_operators", UserManagementPermissions.USER_MANAGEMENT)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errorCode").value(CoreExceptionCodes.Model.Role.RESERVED_NAME));

            assertThat(roleRepository.findByNameIgnoreCase("system_operators")).isEmpty();
        }

        @Test
        void createRole_shouldReturnBadRequest_whenAPermissionIsNotInTheCatalog() throws Exception {
            mockMvc.perform(json(post(ROLES), body(OPERATORS, "NOT_DECLARED")))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errorCode").value(CoreExceptionCodes.Model.Role.UNKNOWN_PERMISSION))
                    .andExpect(jsonPath("$.params.permissions").value("NOT_DECLARED"));

            assertThat(roleRepository.findByNameIgnoreCase(OPERATORS)).isEmpty();
        }
    }

    @Nested
    class UpdateRole {

        @Test
        void updateRole_shouldPersistTheChanges() throws Exception {
            Role operators = roleRepository.save(role(OPERATORS, UserManagementPermissions.USER_MANAGEMENT));

            mockMvc.perform(json(put(ROLE, operators.getUuid()), body("Supervisors", CorePermissions.ROLE_MANAGEMENT)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.name").value("Supervisors"));

            Role updated = roleRepository.findByUuid(operators.getUuid()).orElseThrow();
            assertThat(updated.getName()).isEqualTo("Supervisors");
            assertThat(updated.getPermissions()).containsExactly(CorePermissions.ROLE_MANAGEMENT);
        }

        @Test
        void updateRole_shouldReturnConflict_whenRoleIsASystemRole() throws Exception {
            Role admin = roleRepository.findByCode(SecurityConstants.ADMIN_ROLE_CODE).orElseThrow();

            mockMvc.perform(json(put(ROLE, admin.getUuid()), body(OPERATORS, UserManagementPermissions.USER_MANAGEMENT)))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.errorCode").value(CoreExceptionCodes.Model.Role.SYSTEM_NOT_EDITABLE));

            Role unchanged = roleRepository.findByUuid(admin.getUuid()).orElseThrow();
            assertThat(unchanged.getName()).isEqualTo(systemName(SecurityConstants.ADMIN_ROLE_CODE));
            assertThat(unchanged.getPermissions()).isEmpty();
        }
    }

    @Nested
    class DeleteRoleByUuid {

        @Test
        void deleteRoleByUuid_shouldRemoveTheRole_whenNoActiveUserHasIt() throws Exception {
            Role operators = roleRepository.save(role(OPERATORS, UserManagementPermissions.USER_MANAGEMENT));

            mockMvc.perform(delete(ROLE, operators.getUuid()).with(asRoleManager()))
                    .andExpect(status().isNoContent());

            assertThat(roleRepository.findByUuid(operators.getUuid())).isEmpty();
        }

        @Test
        void deleteRoleByUuid_shouldReturnConflictAndKeepTheRole_whenAnActiveUserHasIt() throws Exception {
            Role operators = roleRepository.save(role(OPERATORS, UserManagementPermissions.USER_MANAGEMENT));
            User holder = user("holder", Language.IT);
            holder.getRoles().add(operators);
            userRepository.save(holder);

            mockMvc.perform(delete(ROLE, operators.getUuid()).with(asRoleManager()))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.errorCode").value(CoreExceptionCodes.Model.Role.IN_USE))
                    .andExpect(jsonPath("$.params.name").value(OPERATORS));

            assertThat(roleRepository.findByUuid(operators.getUuid())).isPresent();
        }

        @Test
        void deleteRoleByUuid_shouldReturnConflictAndKeepTheRole_whenRoleIsASystemRole() throws Exception {
            Role core = roleRepository.findByCode(CorePermissions.NAMESPACE).orElseThrow();

            mockMvc.perform(delete(ROLE, core.getUuid()).with(asRoleManager()))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.errorCode").value(CoreExceptionCodes.Model.Role.SYSTEM_NOT_EDITABLE));

            assertThat(roleRepository.findByUuid(core.getUuid())).isPresent();
        }
    }

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
        return request.with(asRoleManager()).contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private static String body(String name, String... permissions) {
        String permissionList = String.join("\", \"", permissions);
        return """
                {"name": "%s", "description": "Role description", "permissions": ["%s"]}
                """.formatted(name, permissionList);
    }

    private static RequestPostProcessor asRoleManager() {
        return jwtOf(MANAGER_IDENTITY, CorePermissions.ROLE_MANAGEMENT);
    }

    private static String systemName(String code) {
        return SecurityConstants.SYSTEM_ROLE_NAME_PREFIX + code;
    }
}
