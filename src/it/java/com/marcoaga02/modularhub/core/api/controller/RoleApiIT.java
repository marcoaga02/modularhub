package com.marcoaga02.modularhub.core.api.controller;

import com.marcoaga02.modularhub.config.BaseApiIT;
import com.marcoaga02.modularhub.core.api.exception.CoreExceptionCodes;
import com.marcoaga02.modularhub.core.config.PermissionAuthoritiesConverter;
import com.marcoaga02.modularhub.core.domain.model.Language;
import com.marcoaga02.modularhub.core.domain.model.Role;
import com.marcoaga02.modularhub.core.domain.model.RoleTranslation;
import com.marcoaga02.modularhub.core.domain.model.User;
import com.marcoaga02.modularhub.core.domain.repository.RoleRepository;
import com.marcoaga02.modularhub.core.domain.repository.UserRepository;
import com.marcoaga02.modularhub.core.util.constant.CorePermissions;
import com.marcoaga02.modularhub.core.util.constant.SecurityConstants;
import com.marcoaga02.modularhub.modules.taskdule.util.constant.TaskdulePermissions;
import com.marcoaga02.modularhub.modules.usermanagement.util.constant.UserManagementPermissions;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.time.OffsetDateTime;
import java.util.HashSet;
import java.util.Set;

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
    private static final String OPERATORS_IT = "Operatori";
    private static final String ENGLISH_NAME = "$.translations[?(@.language == 'en')].name";
    private static final String ENGLISH_NAMES = "$[*].translations[?(@.language == 'en')].name";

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
        void getAllRoles_shouldListTheSystemRolesByCodeFirstThenTheCustomRolesInCreationOrder() throws Exception {
            roleRepository.save(role("zeta", UserManagementPermissions.USER_READ));
            roleRepository.save(role("Alpha", UserManagementPermissions.USER_UPDATE));

            mockMvc.perform(get(ROLES).with(asRoleManager()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[*].code", contains(SecurityConstants.ADMIN_ROLE_CODE,
                            CorePermissions.NAMESPACE, TaskdulePermissions.NAMESPACE, UserManagementPermissions.NAMESPACE,
                            null, null)))
                    .andExpect(jsonPath(ENGLISH_NAMES, contains(SecurityConstants.ADMIN_ROLE_TEXTS.get(Language.EN).name(),
                            "Role manager", "Project manager", "User manager", "zeta", "Alpha")))
                    .andExpect(jsonPath("$[*].system", contains(true, true, true, true, false, false)))
                    .andExpect(jsonPath("$[*].namespace", contains(CorePermissions.NAMESPACE, CorePermissions.NAMESPACE,
                            TaskdulePermissions.NAMESPACE, UserManagementPermissions.NAMESPACE, UserManagementPermissions.NAMESPACE,
                            UserManagementPermissions.NAMESPACE)));
        }

        @Test
        void getAllRoles_shouldCountTheNotDeletedUsersOfEachRole() throws Exception {
            Role operators = roleRepository.save(role(OPERATORS, UserManagementPermissions.USER_READ));
            saveUserWithRole("holder", operators, false);
            saveUserWithRole("deleted-holder", operators, true);

            mockMvc.perform(get(ROLES).with(asRoleManager()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[*].userCount", contains(0, 0, 0, 0, 1)));
        }

        @Test
        void getAllRoles_shouldComputeThePermissionsOfTheSystemRolesFromTheProviders() throws Exception {
            mockMvc.perform(get(ROLES).with(asRoleManager()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].permissions", hasItems(CorePermissions.ROLE_MANAGEMENT,
                            TaskdulePermissions.PROJECT_READ, UserManagementPermissions.USER_READ)))
                    .andExpect(jsonPath("$[1].permissions", contains(CorePermissions.ROLE_MANAGEMENT)))
                    .andExpect(jsonPath("$[2].permissions", contains(
                            TaskdulePermissions.PROJECT_READ,
                            TaskdulePermissions.PROJECT_CREATE,
                            TaskdulePermissions.PROJECT_UPDATE,
                            TaskdulePermissions.PROJECT_DELETE,
                            TaskdulePermissions.PROJECT_WORKFLOW_MANAGE,
                            TaskdulePermissions.DEFAULT_WORKFLOW_MANAGE,
                            TaskdulePermissions.TASK_CREATE)))
                    .andExpect(jsonPath("$[3].permissions", contains(
                            UserManagementPermissions.USER_READ,
                            UserManagementPermissions.USER_CREATE,
                            UserManagementPermissions.USER_UPDATE,
                            UserManagementPermissions.USER_DELETE,
                            UserManagementPermissions.USER_ROLE_ASSIGNMENT,
                            UserManagementPermissions.USER_PASSWORD_RESET)));
        }
    }

    @Nested
    class GetRoleByUuid {

        @Test
        void getRoleByUuid_shouldReturnTheCustomRoleWithItsStoredPermissions() throws Exception {
            Role operators = roleRepository.save(role(OPERATORS, UserManagementPermissions.USER_READ));

            mockMvc.perform(get(ROLE, operators.getUuid()).with(asRoleManager()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(operators.getUuid()))
                    .andExpect(jsonPath("$.translations[*].language", containsInAnyOrder("en", "it")))
                    .andExpect(jsonPath("$.translations[*].name", contains(OPERATORS, OPERATORS)))
                    .andExpect(jsonPath("$.translations[*].description",
                            contains("description-" + OPERATORS, "description-" + OPERATORS)))
                    .andExpect(jsonPath("$.system").value(false))
                    .andExpect(jsonPath("$.permissions", contains(UserManagementPermissions.USER_READ)))
                    .andExpect(jsonPath("$.userCount").value(0));
        }

        @Test
        void getRoleByUuid_shouldReturnTheTranslatedTextsOfASystemRole() throws Exception {
            Role core = roleRepository.findByCode(CorePermissions.NAMESPACE).orElseThrow();

            mockMvc.perform(get(ROLE, core.getUuid()).with(asRoleManager()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.translations[?(@.language == 'it')].name").value("Gestore ruoli"))
                    .andExpect(jsonPath("$.translations[?(@.language == 'en')].name").value("Role manager"));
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
        void createRole_shouldPersistTheRoleWithTheStrippedNames() throws Exception {
            mockMvc.perform(json(post(ROLES), createBody(UserManagementPermissions.NAMESPACE, "  " + OPERATORS + " ",
                            OPERATORS_IT, UserManagementPermissions.USER_UPDATE, UserManagementPermissions.USER_READ)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath(ENGLISH_NAME).value(OPERATORS))
                    .andExpect(jsonPath("$.namespace").value(UserManagementPermissions.NAMESPACE))
                    .andExpect(jsonPath("$.system").value(false))
                    .andExpect(jsonPath("$.userCount").value(0));

            Role saved = roleRepository.findByTranslatedName(Language.EN, OPERATORS).orElseThrow();
            assertThat(saved.isSystem()).isFalse();
            assertThat(saved.getNamespace()).isEqualTo(UserManagementPermissions.NAMESPACE);
            assertThat(saved.getTranslations())
                    .containsExactlyInAnyOrder(
                            new RoleTranslation(Language.EN, OPERATORS, "Role description"),
                            new RoleTranslation(Language.IT, OPERATORS_IT, "Role description"));
            assertThat(saved.getPermissions())
                    .containsExactlyInAnyOrder(UserManagementPermissions.USER_UPDATE, UserManagementPermissions.USER_READ);
        }

        @Test
        void createRole_shouldReturnConflict_whenAnotherRoleHasTheSameNameInALanguageIgnoringCase() throws Exception {
            roleRepository.save(role(OPERATORS));

            mockMvc.perform(json(post(ROLES), createBody(UserManagementPermissions.NAMESPACE, "Unique", OPERATORS.toUpperCase(),
                            UserManagementPermissions.USER_READ)))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.errorCode").value(CoreExceptionCodes.Model.Role.ALREADY_EXISTS))
                    .andExpect(jsonPath("$.params.language").value("it"));
        }

        @Test
        void createRole_shouldReturnConflict_whenTheNameIsTheTranslatedNameOfASystemRole() throws Exception {
            mockMvc.perform(json(post(ROLES), createBody(UserManagementPermissions.NAMESPACE, "Custom admin", "Amministratore",
                            UserManagementPermissions.USER_READ)))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.errorCode").value(CoreExceptionCodes.Model.Role.ALREADY_EXISTS));

            assertThat(roleRepository.findByTranslatedName(Language.EN, "Custom admin")).isEmpty();
        }

        @Test
        void createRole_shouldReturnBadRequest_whenATranslationIsMissing() throws Exception {
            mockMvc.perform(json(post(ROLES), """
                            {"namespace": "USER_MANAGEMENT", "translations": [{"language": "en", "name": "%s", "description": "Role description"}], "permissions": []}
                            """.formatted(OPERATORS)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errorCode").value(CoreExceptionCodes.Model.Role.TRANSLATIONS_MISSING))
                    .andExpect(jsonPath("$.params.languages").value("it"));

            assertThat(roleRepository.findByTranslatedName(Language.EN, OPERATORS)).isEmpty();
        }

        @Test
        void createRole_shouldReturnBadRequest_whenAPermissionIsNotInTheCatalog() throws Exception {
            mockMvc.perform(json(post(ROLES), createBody(UserManagementPermissions.NAMESPACE, OPERATORS, OPERATORS_IT,
                            "NOT_DECLARED")))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errorCode").value(CoreExceptionCodes.Model.Role.UNKNOWN_PERMISSION))
                    .andExpect(jsonPath("$.params.permissions").value("NOT_DECLARED"));

            assertThat(roleRepository.findByTranslatedName(Language.EN, OPERATORS)).isEmpty();
        }

        @Test
        void createRole_shouldReturnBadRequest_whenNoProviderDeclaresTheNamespace() throws Exception {
            mockMvc.perform(json(post(ROLES), createBody("NOT_DECLARED", OPERATORS, OPERATORS_IT,
                            UserManagementPermissions.USER_READ)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errorCode").value(CoreExceptionCodes.Model.Role.UNKNOWN_NAMESPACE))
                    .andExpect(jsonPath("$.params.namespace").value("NOT_DECLARED"));

            assertThat(roleRepository.findByTranslatedName(Language.EN, OPERATORS)).isEmpty();
        }

        @Test
        void createRole_shouldReturnBadRequest_whenAPermissionBelongsToAnotherNamespace() throws Exception {
            mockMvc.perform(json(post(ROLES), createBody(UserManagementPermissions.NAMESPACE, OPERATORS, OPERATORS_IT,
                            UserManagementPermissions.USER_READ, CorePermissions.ROLE_MANAGEMENT)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errorCode").value(CoreExceptionCodes.Model.Role.PERMISSION_OUTSIDE_NAMESPACE))
                    .andExpect(jsonPath("$.params.namespace").value(UserManagementPermissions.NAMESPACE))
                    .andExpect(jsonPath("$.params.permissions").value(CorePermissions.ROLE_MANAGEMENT));

            assertThat(roleRepository.findByTranslatedName(Language.EN, OPERATORS)).isEmpty();
        }
    }

    @Nested
    class UpdateRole {

        @Test
        void updateRole_shouldPersistTheChanges() throws Exception {
            Role operators = roleRepository.save(role(OPERATORS, UserManagementPermissions.USER_READ));
            saveUserWithRole("holder", operators, false);

            mockMvc.perform(json(put(ROLE, operators.getUuid()), body("Supervisors", "Supervisori",
                            UserManagementPermissions.USER_UPDATE)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath(ENGLISH_NAME).value("Supervisors"))
                    .andExpect(jsonPath("$.userCount").value(1));

            Role updated = roleRepository.findByUuid(operators.getUuid()).orElseThrow();
            assertThat(updated.getTranslations())
                    .extracting(RoleTranslation::getName)
                    .containsExactlyInAnyOrder("Supervisors", "Supervisori");
            assertThat(updated.getPermissions()).containsExactly(UserManagementPermissions.USER_UPDATE);
            assertThat(updated.getNamespace()).isEqualTo(UserManagementPermissions.NAMESPACE);
        }

        @Test
        void updateRole_shouldReturnBadRequestAndKeepTheRole_whenAPermissionIsOutsideTheNamespaceOfTheRole() throws Exception {
            Role operators = roleRepository.save(role(OPERATORS, UserManagementPermissions.USER_READ));

            mockMvc.perform(json(put(ROLE, operators.getUuid()), body(OPERATORS, OPERATORS_IT,
                            CorePermissions.ROLE_MANAGEMENT)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errorCode").value(CoreExceptionCodes.Model.Role.PERMISSION_OUTSIDE_NAMESPACE))
                    .andExpect(jsonPath("$.params.permissions").value(CorePermissions.ROLE_MANAGEMENT));

            assertThat(roleRepository.findByUuid(operators.getUuid()).orElseThrow().getPermissions())
                    .containsExactly(UserManagementPermissions.USER_READ);
        }

        @Test
        void updateRole_shouldAllowSwappingTheNamesBetweenLanguages() throws Exception {
            Role operators = roleRepository.save(role(OPERATORS, UserManagementPermissions.USER_READ));
            operators.setTranslations(new HashSet<>(Set.of(
                    new RoleTranslation(Language.EN, "First", "First description"),
                    new RoleTranslation(Language.IT, "Second", "Second description"))));
            roleRepository.save(operators);

            mockMvc.perform(json(put(ROLE, operators.getUuid()), body("Second", "First",
                            UserManagementPermissions.USER_READ)))
                    .andExpect(status().isOk());

            assertThat(roleRepository.findByTranslatedName(Language.EN, "Second"))
                    .map(Role::getUuid)
                    .contains(operators.getUuid());
        }

        @Test
        void updateRole_shouldReturnConflict_whenRoleIsASystemRole() throws Exception {
            Role admin = roleRepository.findByCode(SecurityConstants.ADMIN_ROLE_CODE).orElseThrow();

            mockMvc.perform(json(put(ROLE, admin.getUuid()), body(OPERATORS, OPERATORS_IT,
                            UserManagementPermissions.USER_READ)))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.errorCode").value(CoreExceptionCodes.Model.Role.SYSTEM_NOT_EDITABLE));

            Role unchanged = roleRepository.findByUuid(admin.getUuid()).orElseThrow();
            assertThat(unchanged.getTranslations())
                    .extracting(RoleTranslation::getName)
                    .containsExactlyInAnyOrder("Administrator", "Amministratore");
            assertThat(unchanged.getPermissions()).isEmpty();
        }
    }

    @Nested
    class DeleteRoleByUuid {

        @Test
        void deleteRoleByUuid_shouldRemoveTheRole_whenNoActiveUserHasIt() throws Exception {
            Role operators = roleRepository.save(role(OPERATORS, UserManagementPermissions.USER_READ));

            mockMvc.perform(delete(ROLE, operators.getUuid()).with(asRoleManager()))
                    .andExpect(status().isNoContent());

            assertThat(roleRepository.findByUuid(operators.getUuid())).isEmpty();
        }

        @Test
        void deleteRoleByUuid_shouldReturnConflictAndKeepTheRole_whenAnActiveUserHasIt() throws Exception {
            Role operators = roleRepository.save(role(OPERATORS, UserManagementPermissions.USER_READ));
            saveUserWithRole("holder", operators, false);

            mockMvc.perform(delete(ROLE, operators.getUuid()).with(asRoleManager()))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.errorCode").value(CoreExceptionCodes.Model.Role.IN_USE));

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

    private void saveUserWithRole(String key, Role role, boolean deleted) {
        User user = user(key, Language.IT);
        user.getRoles().add(role);
        if (deleted) {
            user.setDeletedOn(OffsetDateTime.now());
        }
        userRepository.save(user);
    }

    private static String body(String englishName, String italianName, String... permissions) {
        String permissionList = String.join("\", \"", permissions);
        return """
                {
                    "translations": [
                        {"language": "en", "name": "%s", "description": "Role description"},
                        {"language": "it", "name": "%s", "description": "Role description"}
                    ],
                    "permissions": ["%s"]
                }
                """.formatted(englishName, italianName, permissionList);
    }

    private static String createBody(String namespace, String englishName, String italianName, String... permissions) {
        String permissionList = String.join("\", \"", permissions);
        return """
                {
                    "namespace": "%s",
                    "translations": [
                        {"language": "en", "name": "%s", "description": "Role description"},
                        {"language": "it", "name": "%s", "description": "Role description"}
                    ],
                    "permissions": ["%s"]
                }
                """.formatted(namespace, englishName, italianName, permissionList);
    }

    private static RequestPostProcessor asRoleManager() {
        return jwtOf(MANAGER_IDENTITY, CorePermissions.ROLE_MANAGEMENT);
    }
}
