package com.marcoaga02.modularhub.modules.usermanagement.api.controller;

import com.marcoaga02.modularhub.config.BaseApiIT;
import com.marcoaga02.modularhub.core.api.dto.GenderDTO;
import com.marcoaga02.modularhub.core.api.dto.LanguageDTO;
import com.marcoaga02.modularhub.core.api.exception.CoreExceptionCodes;
import com.marcoaga02.modularhub.core.api.exception.GlobalExceptionHandler;
import com.marcoaga02.modularhub.core.config.PermissionAuthoritiesConverter;
import com.marcoaga02.modularhub.core.domain.model.Language;
import com.marcoaga02.modularhub.core.domain.model.Role;
import com.marcoaga02.modularhub.core.domain.model.User;
import com.marcoaga02.modularhub.core.domain.repository.RoleRepository;
import com.marcoaga02.modularhub.core.domain.repository.UserRepository;
import com.marcoaga02.modularhub.core.util.constant.CorePermissions;
import com.marcoaga02.modularhub.core.util.constant.PaginationHeaders;
import com.marcoaga02.modularhub.core.util.constant.SecurityConstants;
import com.marcoaga02.modularhub.modules.usermanagement.api.dto.UserCreateRequestDTO;
import com.marcoaga02.modularhub.modules.usermanagement.api.dto.UserRolesUpdateRequestDTO;
import com.marcoaga02.modularhub.modules.usermanagement.api.dto.UserUpdateRequestDTO;
import com.marcoaga02.modularhub.modules.usermanagement.api.exception.UserManagementExceptionCodes;
import com.marcoaga02.modularhub.modules.taskdule.util.constant.TaskdulePermissions;
import com.marcoaga02.modularhub.modules.usermanagement.util.constant.UserManagementPermissions;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import tools.jackson.databind.ObjectMapper;

import java.util.Set;

import static com.marcoaga02.modularhub.fixture.UserFixtures.role;
import static com.marcoaga02.modularhub.fixture.UserFixtures.user;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class UserApiIT extends BaseApiIT {

    private static final String USERS = "/user-management/users";
    private static final String USER = "/user-management/users/{uuid}";
    private static final String USER_ROLES = "/user-management/users/{uuid}/roles";
    private static final String ADMIN_FULL_NAME = "firstname-admin lastname-admin";
    private static final String NEW_IDENTITY_ID = "new-identity-id";

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private PermissionAuthoritiesConverter permissionAuthoritiesConverter;

    @Autowired
    private ObjectMapper objectMapper;

    private Role adminRole;

    private User admin;

    private User mario;

    @BeforeEach
    void setUp() {
        adminRole = roleRepository.findByCode(SecurityConstants.ADMIN_ROLE_CODE).orElseThrow();
        User adminUser = user("admin", Language.IT);
        adminUser.getRoles().add(adminRole);
        admin = userRepository.save(adminUser);
        mario = userRepository.save(user("mario", Language.IT));
    }

    @AfterEach
    void cleanUp() {
        userRepository.deleteAll();
    }

    @Nested
    class Security {

        @Test
        void users_shouldReturnUnauthorized_whenTokenIsMissing() throws Exception {
            mockMvc.perform(get(USERS))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.errorCode").value(CoreExceptionCodes.Access.UNAUTHORIZED));
        }

        @Test
        void users_shouldReturnForbidden_whenUserManagementPermissionIsMissing() throws Exception {
            mockMvc.perform(get(USERS).with(jwtOf(admin.getIdentityId())))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.errorCode").value(CoreExceptionCodes.Access.DENIED));
        }

        @Test
        void users_shouldReturnOk_whenPermissionComesFromTheAdminRoleStoredInDatabase() throws Exception {
            mockMvc.perform(get(USERS).with(withPermissionsFromDatabase(admin)))
                    .andExpect(status().isOk());
        }

        @Test
        void users_shouldReturnForbidden_whenUserHasNoRolesInDatabase() throws Exception {
            mockMvc.perform(get(USERS).with(withPermissionsFromDatabase(mario)))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.errorCode").value(CoreExceptionCodes.Access.DENIED));
        }

        @Test
        void users_shouldReturnOk_whenPermissionComesFromTheUserManagementSystemRole() throws Exception {
            User manager = userWithSystemRole("manager", UserManagementPermissions.NAMESPACE);

            mockMvc.perform(get(USERS).with(withPermissionsFromDatabase(manager)))
                    .andExpect(status().isOk());
        }

        @Test
        void users_shouldReturnForbidden_whenUserHasOnlyTheSystemRoleOfAnotherProvider() throws Exception {
            User coreManager = userWithSystemRole("core-manager", CorePermissions.NAMESPACE);

            mockMvc.perform(get(USERS).with(withPermissionsFromDatabase(coreManager)))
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
    class GetAssignableRoles {

        @AfterEach
        void cleanUpRoles() {
            roleRepository.deleteAll(roleRepository.findAll().stream().filter(r -> !r.isSystem()).toList());
        }

        @Test
        void getAssignableRoles_shouldListTheSystemRolesFirstThenTheCustomRoles() throws Exception {
            roleRepository.save(role("custom", UserManagementPermissions.USER_READ));

            mockMvc.perform(get("/user-management/users/assignable-roles").with(asAdmin()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(5))
                    .andExpect(jsonPath("$[*].admin", contains(true, false, false, false, false)))
                    .andExpect(jsonPath("$[*].namespace", contains(CorePermissions.NAMESPACE, CorePermissions.NAMESPACE,
                            TaskdulePermissions.NAMESPACE, UserManagementPermissions.NAMESPACE,
                            UserManagementPermissions.NAMESPACE)))
                    .andExpect(jsonPath("$[4].translations[*].name", contains("custom", "custom")))
                    .andExpect(jsonPath("$[*].system", contains(true, true, true, true, false)));
        }

        @Test
        void getAssignableRoles_shouldNotListTheAdminRole_whenTheCurrentUserIsNotAdmin() throws Exception {
            mockMvc.perform(get("/user-management/users/assignable-roles")
                            .with(jwtOf(mario.getIdentityId(), UserManagementPermissions.USER_ROLE_ASSIGNMENT)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[*].admin", contains(false, false, false)));
        }
    }

    @Nested
    class GetAllUsers {

        @Test
        void getAllUsers_shouldReturnFilteredSortedPageWithPaginationHeaders() throws Exception {
            userRepository.save(user("maria", Language.IT));

            mockMvc.perform(get(USERS).with(asAdmin())
                            .param("text", "MAR")
                            .param("page", "0")
                            .param("size", "1")
                            .param("sort", "firstname,desc"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[*].username", contains("username-mario")))
                    .andExpect(header().string(PaginationHeaders.TOTAL_COUNT, "2"))
                    .andExpect(header().string(PaginationHeaders.TOTAL_PAGES, "2"))
                    .andExpect(header().string(PaginationHeaders.CURRENT_PAGE, "0"))
                    .andExpect(header().string(PaginationHeaders.PAGE_SIZE, "1"));
        }
    }

    @Nested
    class GetUserByUuid {

        @Test
        void getUserByUuid_shouldReturnUserWithRolesAndAuditFullNames() throws Exception {
            String uuid = createUserAsAdmin();
            mockMvc.perform(json(put(USER_ROLES, uuid), rolesRequest(adminRole.getUuid())))
                    .andExpect(status().isOk());

            mockMvc.perform(get(USER, uuid).with(asAdmin()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(uuid))
                    .andExpect(jsonPath("$.language").value("it"))
                    .andExpect(jsonPath("$.roles[0].id").value(adminRole.getUuid()))
                    .andExpect(jsonPath("$.roles[0].system").value(true))
                    .andExpect(jsonPath("$.audit.createdBy").value(ADMIN_FULL_NAME))
                    .andExpect(jsonPath("$.audit.updatedBy").value(ADMIN_FULL_NAME))
                    .andExpect(jsonPath("$.audit.createdOn").isNotEmpty());
        }

        @Test
        void getUserByUuid_shouldReturnNotFound_whenUserDoesNotExist() throws Exception {
            mockMvc.perform(get(USER, "unknown").with(asAdmin()))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.errorCode").value(UserManagementExceptionCodes.Model.User.NOT_FOUND));
        }
    }

    @Nested
    class CreateUser {

        @Test
        void createUser_shouldPersistUserAuditedWithCurrentIdentity_whenRequestIsValid() throws Exception {
            String uuid = createUserAsAdmin();

            User saved = userRepository.findByUuidAndDeletedOnIsNull(uuid).orElseThrow();
            assertThat(saved)
                    .extracting(User::getIdentityId, User::getUsername, User::getCreatedBy)
                    .containsExactly(NEW_IDENTITY_ID, "username-new", admin.getIdentityId());
            assertThat(saved.getCreatedOn()).isNotNull();
        }

        @Test
        void createUser_shouldReturnConflictWithValue_whenUsernameIsTaken() throws Exception {
            mockMvc.perform(json(post(USERS), createRequest().username(mario.getUsername())))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.errorCode")
                            .value(UserManagementExceptionCodes.Model.User.ALREADY_EXISTS_USERNAME))
                    .andExpect(jsonPath("$.params.value").value(mario.getUsername()));

            verifyNoInteractions(identityProvider);
        }

        @Test
        void createUser_shouldReturnBadRequestWithInvalidFields_whenBodyIsInvalid() throws Exception {
            mockMvc.perform(json(post(USERS), createRequest().password(null).email("not-an-email")))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errorCode").value(CoreExceptionCodes.Validation.INVALID_FIELDS))
                    .andExpect(jsonPath("$.params." + GlobalExceptionHandler.FIELDS_PARAM,
                            containsInAnyOrder("password", "email")));

            verifyNoInteractions(identityProvider);
        }

        @Test
        void createUser_shouldDeleteIdentityUserAndPersistNothing_whenSaveFails() throws Exception {
            String tooLongIdentityId = "x".repeat(300);
            when(identityProvider.createUser(any())).thenReturn(tooLongIdentityId);

            mockMvc.perform(json(post(USERS), createRequest()))
                    .andExpect(status().isInternalServerError());

            verify(identityProvider).deleteUser(tooLongIdentityId);
            assertThat(userRepository.findByIdentityId(tooLongIdentityId)).isEmpty();
        }
    }

    @Nested
    class UpdateUser {

        @Test
        void updateUser_shouldPersistChangesAuditedWithCurrentIdentity() throws Exception {
            mockMvc.perform(json(put(USER, mario.getUuid()), updateRequest(mario).firstname("Luigi")))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.firstname").value("Luigi"));

            User updated = userRepository.findByUuidAndDeletedOnIsNull(mario.getUuid()).orElseThrow();
            assertThat(updated)
                    .extracting(User::getFirstname, User::getUpdatedBy)
                    .containsExactly("Luigi", admin.getIdentityId());
        }

        @Test
        void updateUser_shouldReturnConflict_whenEmailBelongsToAnotherUser() throws Exception {
            mockMvc.perform(json(put(USER, mario.getUuid()), updateRequest(mario).email(admin.getEmail())))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.errorCode")
                            .value(UserManagementExceptionCodes.Model.User.ALREADY_EXISTS_EMAIL));

            verify(identityProvider, never()).updateUser(anyString(), any());
        }

        @Test
        void updateUser_shouldKeepTheRoles() throws Exception {
            mockMvc.perform(json(put(USER, admin.getUuid()), updateRequest(admin).firstname("Luigi")))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.roles[0].id").value(adminRole.getUuid()));
        }

        @Test
        void updateUser_shouldReturnForbiddenAndKeepTheAdminEnabled_whenDisablingTheLastAdmin() throws Exception {
            mockMvc.perform(json(put(USER, admin.getUuid()), updateRequest(admin).enabled(false)))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.errorCode").value(UserManagementExceptionCodes.Model.User.LAST_ADMIN));

            assertThat(userRepository.countByRolesCodeAndEnabledTrueAndDeletedOnIsNull(SecurityConstants.ADMIN_ROLE_CODE))
                    .isEqualTo(1);
            verify(identityProvider, never()).updateUser(anyString(), any());
        }
    }

    @Nested
    class UpdateUserRoles {

        @Test
        void updateUserRoles_shouldPersistTheRoles_whenUserHasOnlyTheRoleAssignmentPermission() throws Exception {
            mockMvc.perform(put(USER_ROLES, mario.getUuid())
                            .with(jwtOf(admin.getIdentityId(), UserManagementPermissions.USER_ROLE_ASSIGNMENT))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(rolesRequest(adminRole.getUuid()))))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.roles[0].id").value(adminRole.getUuid()));

            assertThat(userRepository.countByRolesCodeAndEnabledTrueAndDeletedOnIsNull(SecurityConstants.ADMIN_ROLE_CODE))
                    .isEqualTo(2);
            verifyNoInteractions(identityProvider);
        }

        @Test
        void updateUserRoles_shouldReturnForbiddenAndKeepTheRole_whenRemovingAdminFromTheLastAdmin() throws Exception {
            mockMvc.perform(json(put(USER_ROLES, admin.getUuid()), rolesRequest()))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.errorCode").value(UserManagementExceptionCodes.Model.User.LAST_ADMIN));

            assertThat(userRepository.countByRolesCodeAndEnabledTrueAndDeletedOnIsNull(SecurityConstants.ADMIN_ROLE_CODE))
                    .isEqualTo(1);
        }

        @Test
        void updateUserRoles_shouldReturnNotFound_whenARoleDoesNotExist() throws Exception {
            mockMvc.perform(json(put(USER_ROLES, mario.getUuid()), rolesRequest("unknown-role")))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.errorCode").value(CoreExceptionCodes.Model.Role.NOT_FOUND));
        }
    }

    @Nested
    class DeleteUserByUuid {

        @Test
        void deleteUserByUuid_shouldSoftDeleteUser_whenUserIsNotTheCurrentOne() throws Exception {
            mockMvc.perform(delete(USER, mario.getUuid()).with(asAdmin()))
                    .andExpect(status().isNoContent());

            User deleted = userRepository.findByIdentityId(mario.getIdentityId()).orElseThrow();
            assertThat(deleted.getDeletedBy()).isEqualTo(admin.getIdentityId());
            assertThat(deleted.getDeletedOn()).isNotNull();
            verify(identityProvider).deleteUser(mario.getIdentityId());
        }

        @Test
        void deleteUserByUuid_shouldReturnForbiddenAndKeepUser_whenUserDeletesItself() throws Exception {
            mario.getRoles().add(adminRole);
            userRepository.save(mario);

            mockMvc.perform(delete(USER, admin.getUuid()).with(asAdmin()))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.errorCode").value(CoreExceptionCodes.Model.Account.SELF_DELETION));

            assertThat(userRepository.findByUuidAndDeletedOnIsNull(admin.getUuid())).isPresent();
            verify(identityProvider, never()).deleteUser(anyString());
        }

        @Test
        void deleteUserByUuid_shouldReturnForbiddenAndKeepUser_whenDeletingTheLastAdmin() throws Exception {
            mockMvc.perform(delete(USER, admin.getUuid()).with(asAdmin()))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.errorCode").value(UserManagementExceptionCodes.Model.User.LAST_ADMIN));

            assertThat(userRepository.findByUuidAndDeletedOnIsNull(admin.getUuid())).isPresent();
            verify(identityProvider, never()).deleteUser(anyString());
        }
    }

    @Nested
    class ResetPassword {

        @Test
        void resetPassword_shouldResetIdentityUserPassword() throws Exception {
            mockMvc.perform(post(USER + "/reset-password", mario.getUuid()).with(asAdmin()))
                    .andExpect(status().isNoContent());

            verify(identityProvider).resetPassword(mario.getIdentityId());
        }
    }

    @Nested
    class AdminProtection {

        @Test
        void updateUser_shouldReturnForbiddenAndKeepTheEmail_whenANonAdminUpdatesAnAdmin() throws Exception {
            assertAdminRequired(jsonAsMario(put(USER, admin.getUuid()), updateRequest(admin).email("mario@evil.com"),
                    UserManagementPermissions.USER_UPDATE));

            assertThat(userRepository.findByUuidAndDeletedOnIsNull(admin.getUuid()))
                    .map(User::getEmail)
                    .contains(admin.getEmail());
        }

        @Test
        void resetPassword_shouldReturnForbidden_whenANonAdminResetsThePasswordOfAnAdmin() throws Exception {
            assertAdminRequired(post(USER + "/reset-password", admin.getUuid())
                    .with(jwtOf(mario.getIdentityId(), UserManagementPermissions.USER_PASSWORD_RESET)));
        }

        @Test
        void deleteUserByUuid_shouldReturnForbiddenAndKeepTheUser_whenANonAdminDeletesAnAdmin() throws Exception {
            assertAdminRequired(delete(USER, admin.getUuid())
                    .with(jwtOf(mario.getIdentityId(), UserManagementPermissions.USER_DELETE)));

            assertThat(userRepository.findByUuidAndDeletedOnIsNull(admin.getUuid())).isPresent();
        }

        @Test
        void updateUserRoles_shouldReturnForbidden_whenANonAdminAssignsTheAdminRoleToItself() throws Exception {
            assertAdminRequired(jsonAsMario(put(USER_ROLES, mario.getUuid()), rolesRequest(adminRole.getUuid()),
                    UserManagementPermissions.USER_ROLE_ASSIGNMENT));

            assertThat(activeAdmins()).isEqualTo(1);
        }

        @Test
        void updateUserRoles_shouldReturnForbidden_whenANonAdminRemovesTheRolesOfAnAdmin() throws Exception {
            assertAdminRequired(jsonAsMario(put(USER_ROLES, admin.getUuid()), rolesRequest(),
                    UserManagementPermissions.USER_ROLE_ASSIGNMENT));

            assertThat(activeAdmins()).isEqualTo(1);
        }

        @Test
        void updateUser_shouldReturnOk_whenANonAdminUpdatesANormalUser() throws Exception {
            User luigi = userRepository.save(user("luigi", Language.IT));

            mockMvc.perform(jsonAsMario(put(USER, luigi.getUuid()), updateRequest(luigi).firstname("Gino"),
                            UserManagementPermissions.USER_UPDATE))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.firstname").value("Gino"));
        }

        @Test
        void resetPassword_shouldReturnNoContent_whenAnAdminResetsThePasswordOfAnAdmin() throws Exception {
            mockMvc.perform(post(USER + "/reset-password", admin.getUuid()).with(asAdmin()))
                    .andExpect(status().isNoContent());

            verify(identityProvider).resetPassword(admin.getIdentityId());
        }

        private MockHttpServletRequestBuilder jsonAsMario(MockHttpServletRequestBuilder request, Object body,
                                                         String permission) {
            return request.with(jwtOf(mario.getIdentityId(), permission))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(body));
        }

        private void assertAdminRequired(MockHttpServletRequestBuilder request) throws Exception {
            mockMvc.perform(request)
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.errorCode").value(UserManagementExceptionCodes.Model.User.ADMIN_REQUIRED));

            verifyNoInteractions(identityProvider);
        }

        private long activeAdmins() {
            return userRepository.countByRolesCodeAndEnabledTrueAndDeletedOnIsNull(SecurityConstants.ADMIN_ROLE_CODE);
        }
    }

    private String createUserAsAdmin() throws Exception {
        when(identityProvider.createUser(any())).thenReturn(NEW_IDENTITY_ID);

        String body = mockMvc.perform(json(post(USERS), createRequest()))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return objectMapper.readTree(body).get("id").asString();
    }

    private RequestPostProcessor asAdmin() {
        return jwtOf(admin.getIdentityId(),
                UserManagementPermissions.USER_READ,
                UserManagementPermissions.USER_CREATE,
                UserManagementPermissions.USER_UPDATE,
                UserManagementPermissions.USER_DELETE,
                UserManagementPermissions.USER_ROLE_ASSIGNMENT,
                UserManagementPermissions.USER_PASSWORD_RESET);
    }

    private MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, Object body) {
        return request.with(asAdmin())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body));
    }

    private UserCreateRequestDTO createRequest() {
        return new UserCreateRequestDTO()
                .firstname("firstname-new")
                .lastname("lastname-new")
                .gender(GenderDTO.F)
                .language(LanguageDTO.IT)
                .taxIdNumber("TAX-new")
                .email("new@test.com")
                .username("username-new")
                .password("password")
                .enabled(true);
    }

    private static UserRolesUpdateRequestDTO rolesRequest(String... roleIds) {
        return new UserRolesUpdateRequestDTO().roleIds(Set.of(roleIds));
    }

    private UserUpdateRequestDTO updateRequest(User user) {
        return new UserUpdateRequestDTO()
                .firstname(user.getFirstname())
                .lastname(user.getLastname())
                .gender(GenderDTO.M)
                .language(LanguageDTO.IT)
                .taxIdNumber(user.getTaxIdNumber())
                .email(user.getEmail())
                .username(user.getUsername())
                .enabled(true);
    }
}
