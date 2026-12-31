package com.marcoaga02.modularhub.core.domain.service;

import com.marcoaga02.modularhub.core.api.dto.LanguageDTO;
import com.marcoaga02.modularhub.core.api.dto.RoleCreateRequestDTO;
import com.marcoaga02.modularhub.core.api.dto.RoleResponseDTO;
import com.marcoaga02.modularhub.core.api.dto.RoleSummaryDTO;
import com.marcoaga02.modularhub.core.api.dto.RoleTranslationDTO;
import com.marcoaga02.modularhub.core.api.dto.RoleUpdateRequestDTO;
import com.marcoaga02.modularhub.core.api.exception.ApplicationException;
import com.marcoaga02.modularhub.core.api.exception.CoreExceptionCodes;
import com.marcoaga02.modularhub.core.api.exception.role.InvalidRoleTranslationsException;
import com.marcoaga02.modularhub.core.api.exception.role.RoleAlreadyExistsException;
import com.marcoaga02.modularhub.core.api.exception.role.RoleInUseException;
import com.marcoaga02.modularhub.core.api.exception.role.RoleNotFoundException;
import com.marcoaga02.modularhub.core.api.exception.role.RolePermissionOutsideNamespaceException;
import com.marcoaga02.modularhub.core.api.exception.role.SystemRoleNotEditableException;
import com.marcoaga02.modularhub.core.api.exception.role.UnknownPermissionException;
import com.marcoaga02.modularhub.core.api.exception.role.UnknownRoleNamespaceException;
import com.marcoaga02.modularhub.core.api.mapper.RoleMapper;
import com.marcoaga02.modularhub.core.domain.model.Language;
import com.marcoaga02.modularhub.core.domain.model.Role;
import com.marcoaga02.modularhub.core.domain.repository.RoleRepository;
import com.marcoaga02.modularhub.core.domain.repository.RoleUserCount;
import com.marcoaga02.modularhub.core.domain.repository.UserRepository;
import com.marcoaga02.modularhub.core.util.constant.CorePermissions;
import com.marcoaga02.modularhub.core.util.constant.SecurityConstants;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static com.marcoaga02.modularhub.fixture.UserFixtures.ROLE_NAMESPACE;
import static com.marcoaga02.modularhub.fixture.UserFixtures.adminRole;
import static com.marcoaga02.modularhub.fixture.UserFixtures.role;
import static com.marcoaga02.modularhub.fixture.UserFixtures.roleInNamespace;
import static com.marcoaga02.modularhub.fixture.UserFixtures.systemRole;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RoleServiceTest {

    private static final String UNKNOWN_UUID = "unknown-uuid";
    private static final String ROLE_NAME = "Operators";
    private static final String ROLE_NAME_IT = "Operatori";
    private static final String USERS = "USER_MANAGEMENT:USER_READ";
    private static final String ROLES = CorePermissions.ROLE_MANAGEMENT;
    private static final String USERS_NAMESPACE = "USERS_NAMESPACE";
    private static final String UNKNOWN_NAMESPACE = "UNKNOWN_NAMESPACE";
    private static final Sort CREATION_ORDER = Sort.by("id");

    @Mock
    private RoleRepository roleRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private RoleMapper roleMapper;

    @Mock
    private PermissionService permissionService;

    @Mock
    private AccountService accountService;

    @InjectMocks
    private RoleService roleService;

    @Nested
    class GetAssignableRoles {

        @Test
        void getAssignableRoles_shouldReturnSystemRolesFirstThenCustomRolesInCreationOrder() {
            Role zeta = role("zeta");
            Role admin = adminRole();
            Role alpha = role("Alpha");
            when(accountService.isCurrentUserAdmin()).thenReturn(true);
            when(roleRepository.findAll(CREATION_ORDER)).thenReturn(List.of(zeta, admin, alpha));
            mockToSummary(zeta, admin, alpha);

            assertThat(roleService.getAssignableRoles())
                    .extracting(RoleSummaryDTO::getId)
                    .containsExactly(admin.getUuid(), zeta.getUuid(), alpha.getUuid());
            verify(roleRepository).findAll(CREATION_ORDER);
            verify(roleMapper).toSummary(zeta);
            verify(roleMapper).toSummary(admin);
            verify(roleMapper).toSummary(alpha);
        }

        @Test
        void getAssignableRoles_shouldLeaveOutOnlyTheAdminRole_whenTheCurrentUserIsNotAdmin() {
            Role admin = adminRole();
            Role system = systemRole(USERS_NAMESPACE);
            Role custom = role("custom");
            when(accountService.isCurrentUserAdmin()).thenReturn(false);
            when(roleRepository.findAll(CREATION_ORDER)).thenReturn(List.of(admin, system, custom));
            mockToSummary(system, custom);

            assertThat(roleService.getAssignableRoles())
                    .extracting(RoleSummaryDTO::getId)
                    .containsExactly(system.getUuid(), custom.getUuid());
            verify(accountService).isCurrentUserAdmin();
            verify(roleMapper, never()).toSummary(admin);
        }

        @Test
        void getAssignableRoles_shouldReturnEmptyList_whenNoRoleExists() {
            when(roleRepository.findAll(CREATION_ORDER)).thenReturn(List.of());

            assertThat(roleService.getAssignableRoles()).isEmpty();
            verify(roleRepository).findAll(CREATION_ORDER);
        }

        private void mockToSummary(Role... roles) {
            for (Role role : roles) {
                when(roleMapper.toSummary(role)).thenReturn(new RoleSummaryDTO().id(role.getUuid()));
            }
        }
    }

    @Nested
    class GetAllRoles {

        @Test
        void getAllRoles_shouldReturnSystemRolesByCodeFirstThenCustomRolesInCreationOrder() {
            Role zeta = role("zeta");
            Role usersSystem = systemRole(USERS_NAMESPACE);
            Role alpha = role("Alpha");
            Role admin = adminRole();
            when(roleRepository.findAll(CREATION_ORDER)).thenReturn(List.of(zeta, usersSystem, alpha, admin));
            mockToResponse(zeta, usersSystem, alpha, admin);

            assertThat(roleService.getAllRoles())
                    .extracting(RoleResponseDTO::getId)
                    .containsExactly(admin.getUuid(), usersSystem.getUuid(), zeta.getUuid(), alpha.getUuid());
            verify(roleRepository).findAll(CREATION_ORDER);
        }

        @Test
        void getAllRoles_shouldSetTheUserCountOfEachRoleAndZeroForRolesWithoutUsers() {
            Role assigned = role("assigned");
            Role unassigned = role("unassigned");
            when(roleRepository.findAll(CREATION_ORDER)).thenReturn(List.of(assigned, unassigned));
            when(userRepository.countUsersByRole()).thenReturn(List.of(new RoleUserCount(assigned.getUuid(), 3L)));
            mockToResponse(assigned, unassigned);

            assertThat(roleService.getAllRoles())
                    .extracting(RoleResponseDTO::getUserCount)
                    .containsExactly(3L, 0L);
            verify(userRepository).countUsersByRole();
            verifyNoMoreInteractions(userRepository);
        }

        @Test
        void getAllRoles_shouldComputePermissionsOfSystemRolesAndKeepStoredOnesOfCustomRoles() {
            Role admin = adminRole();
            Role custom = role(ROLE_NAME, USERS);
            when(roleRepository.findAll(CREATION_ORDER)).thenReturn(List.of(custom, admin));
            mockToResponse(admin, custom);
            when(permissionService.getSystemRolePermissions(SecurityConstants.ADMIN_ROLE_CODE)).thenReturn(Set.of(USERS, ROLES));

            List<RoleResponseDTO> roles = roleService.getAllRoles();

            assertThat(roles).hasSize(2);
            assertThat(roles.getFirst().getPermissions()).containsExactlyInAnyOrder(USERS, ROLES);
            assertThat(roles.getLast().getPermissions()).containsExactly(USERS);
            verify(permissionService).getSystemRolePermissions(SecurityConstants.ADMIN_ROLE_CODE);
            verifyNoMoreInteractions(permissionService);
        }

        @Test
        void getAllRoles_shouldReturnEmptyList_whenNoRoleExists() {
            when(roleRepository.findAll(CREATION_ORDER)).thenReturn(List.of());

            assertThat(roleService.getAllRoles()).isEmpty();
            verifyNoInteractions(roleMapper, permissionService);
        }
    }

    @Nested
    class GetRoleByUuid {

        @Test
        void getRoleByUuid_shouldReturnTheRoleWithItsStoredPermissionsAndUserCount_whenCustomRoleExists() {
            Role custom = role(ROLE_NAME, USERS);
            mockExisting(custom);
            mockToResponse(custom);
            when(userRepository.countByRolesUuidAndDeletedOnIsNull(custom.getUuid())).thenReturn(2L);

            RoleResponseDTO response = roleService.getRoleByUuid(custom.getUuid());

            assertThat(response)
                    .extracting(RoleResponseDTO::getId, RoleResponseDTO::getPermissions, RoleResponseDTO::getUserCount)
                    .containsExactly(custom.getUuid(), Set.of(USERS), 2L);
            verify(roleMapper).toResponse(custom);
            verify(userRepository).countByRolesUuidAndDeletedOnIsNull(custom.getUuid());
            verifyNoInteractions(permissionService);
        }

        @Test
        void getRoleByUuid_shouldReturnThePermissionsOfTheProvider_whenRoleIsASystemRole() {
            Role usersSystem = systemRole(USERS_NAMESPACE);
            mockExisting(usersSystem);
            mockToResponse(usersSystem);
            when(permissionService.getSystemRolePermissions(USERS_NAMESPACE)).thenReturn(Set.of(USERS));

            assertThat(roleService.getRoleByUuid(usersSystem.getUuid()).getPermissions()).containsExactly(USERS);
            verify(permissionService).getSystemRolePermissions(USERS_NAMESPACE);
        }

        @Test
        void getRoleByUuid_shouldThrowRoleNotFoundException_whenRoleDoesNotExist() {
            when(roleRepository.findByUuid(UNKNOWN_UUID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> roleService.getRoleByUuid(UNKNOWN_UUID))
                    .isInstanceOfSatisfying(RoleNotFoundException.class, ex ->
                            assertThat(ex.getErrorCode()).isEqualTo(CoreExceptionCodes.Model.Role.NOT_FOUND));
            verifyNoInteractions(roleMapper, permissionService, userRepository);
        }
    }

    @Nested
    class CreateRole {

        @Test
        void createRole_shouldSaveANewCustomRoleAndReturnItWithoutUsers_whenRequestIsValid() {
            RoleCreateRequestDTO request = createRequest(USERS);
            mockNamespaceExists();
            mockCatalog(USERS);
            mockScopePermissions(USERS);
            when(roleRepository.save(any(Role.class))).then(returnsFirstArg());
            RoleResponseDTO response = new RoleResponseDTO();
            when(roleMapper.toResponse(any(Role.class))).thenReturn(response);

            assertThat(roleService.createRole(request)).isSameAs(response);

            Role saved = captureSavedRole();
            assertThat(saved.isSystem()).isFalse();
            assertThat(response.getUserCount()).isZero();
            verify(roleMapper).updateEntity(request, saved);
            verify(roleMapper).toResponse(saved);
            verify(roleRepository).findByTranslatedName(Language.EN, ROLE_NAME);
            verify(roleRepository).findByTranslatedName(Language.IT, ROLE_NAME_IT);
            verify(permissionService).hasNamespace(ROLE_NAMESPACE);
            verify(permissionService).getNamespacePermissions(ROLE_NAMESPACE);
            verifyNoInteractions(userRepository);
        }

        @Test
        void createRole_shouldStripTheNamesBeforeValidatingAndSaving() {
            RoleCreateRequestDTO request = createRequest(List.of(
                    translation(LanguageDTO.EN, "  " + ROLE_NAME + " "),
                    translation(LanguageDTO.IT, " " + ROLE_NAME_IT)), USERS);
            mockNamespaceExists();
            mockCatalog(USERS);
            mockScopePermissions(USERS);
            when(roleRepository.save(any(Role.class))).then(returnsFirstArg());
            when(roleMapper.toResponse(any(Role.class))).thenReturn(new RoleResponseDTO());

            roleService.createRole(request);

            assertThat(request.getTranslations())
                    .extracting(RoleTranslationDTO::getName)
                    .containsExactly(ROLE_NAME, ROLE_NAME_IT);
            verify(roleRepository).findByTranslatedName(Language.EN, ROLE_NAME);
            verify(roleRepository).findByTranslatedName(Language.IT, ROLE_NAME_IT);
        }

        @Test
        void createRole_shouldStripTheDescriptions() {
            RoleCreateRequestDTO request = createRequest(List.of(
                    translation(LanguageDTO.EN, ROLE_NAME).description("  Day to day operators "),
                    translation(LanguageDTO.IT, ROLE_NAME_IT).description(" Operatori di tutti i giorni  ")), USERS);
            mockNamespaceExists();
            mockCatalog(USERS);
            mockScopePermissions(USERS);
            when(roleRepository.save(any(Role.class))).then(returnsFirstArg());
            when(roleMapper.toResponse(any(Role.class))).thenReturn(new RoleResponseDTO());

            roleService.createRole(request);

            assertThat(request.getTranslations())
                    .extracting(RoleTranslationDTO::getDescription)
                    .containsExactly("Day to day operators", "Operatori di tutti i giorni");
            Role saved = captureSavedRole();
            verify(roleMapper).updateEntity(request, saved);
        }

        @Test
        void createRole_shouldThrowInvalidRoleTranslationsException_whenALanguageIsMissing() {
            RoleCreateRequestDTO request = createRequest(List.of(translation(LanguageDTO.EN, ROLE_NAME)), USERS);
            mockNamespaceExists();

            assertError(() -> roleService.createRole(request), InvalidRoleTranslationsException.class,
                    CoreExceptionCodes.Model.Role.TRANSLATIONS_MISSING, Map.of("languages", "it"));
            assertNothingSaved();
        }

        @Test
        void createRole_shouldListEveryMissingLanguage_whenThereAreNoTranslations() {
            RoleCreateRequestDTO request = createRequest(List.of(), USERS);
            mockNamespaceExists();

            assertError(() -> roleService.createRole(request), InvalidRoleTranslationsException.class,
                    CoreExceptionCodes.Model.Role.TRANSLATIONS_MISSING, Map.of("languages", "en, it"));
            assertNothingSaved();
        }

        @Test
        void createRole_shouldThrowInvalidRoleTranslationsException_whenALanguageIsRepeated() {
            RoleCreateRequestDTO request = createRequest(List.of(
                    translation(LanguageDTO.EN, ROLE_NAME),
                    translation(LanguageDTO.IT, ROLE_NAME_IT),
                    translation(LanguageDTO.IT, "Altro")), USERS);
            mockNamespaceExists();

            assertError(() -> roleService.createRole(request), InvalidRoleTranslationsException.class,
                    CoreExceptionCodes.Model.Role.TRANSLATIONS_DUPLICATED, Map.of("languages", "it"));
            assertNothingSaved();
        }

        @Test
        void createRole_shouldThrowUnknownPermissionExceptionListingTheUnknownOnes_whenAPermissionIsNotInTheCatalog() {
            RoleCreateRequestDTO request = createRequest(USERS, "REMOVED", "TYPO");
            mockNamespaceExists();
            mockCatalog(USERS, ROLES);

            assertError(() -> roleService.createRole(request), UnknownPermissionException.class,
                    CoreExceptionCodes.Model.Role.UNKNOWN_PERMISSION, Map.of("permissions", "REMOVED, TYPO"));
            assertNothingSaved();
        }

        @Test
        void createRole_shouldThrowRoleAlreadyExistsException_whenAnotherRoleHasTheSameNameInALanguage() {
            RoleCreateRequestDTO request = createRequest(USERS);
            mockNamespaceExists();
            mockCatalog(USERS);
            mockScopePermissions(USERS);
            when(roleRepository.findByTranslatedName(any(Language.class), anyString())).thenReturn(Optional.empty());
            when(roleRepository.findByTranslatedName(Language.IT, ROLE_NAME_IT)).thenReturn(Optional.of(adminRole()));

            assertError(() -> roleService.createRole(request), RoleAlreadyExistsException.class,
                    CoreExceptionCodes.Model.Role.ALREADY_EXISTS, Map.of("name", ROLE_NAME_IT, "language", "it"));
            assertNothingSaved();
        }

        @Test
        void createRole_shouldThrowUnknownRoleNamespaceException_whenNoProviderDeclaresTheNamespace() {
            RoleCreateRequestDTO request = createRequest(USERS).namespace(UNKNOWN_NAMESPACE);
            when(permissionService.hasNamespace(UNKNOWN_NAMESPACE)).thenReturn(false);

            assertError(() -> roleService.createRole(request), UnknownRoleNamespaceException.class,
                    CoreExceptionCodes.Model.Role.UNKNOWN_NAMESPACE, Map.of("namespace", UNKNOWN_NAMESPACE));
            assertNothingSaved();
            verify(permissionService).hasNamespace(UNKNOWN_NAMESPACE);
            verifyNoMoreInteractions(permissionService);
        }

        @Test
        void createRole_shouldThrowRolePermissionOutsideNamespaceExceptionListingThem_whenAPermissionBelongsToAnotherScope() {
            RoleCreateRequestDTO request = createRequest(USERS, ROLES);
            mockNamespaceExists();
            mockCatalog(USERS, ROLES);
            mockScopePermissions(USERS);

            assertError(() -> roleService.createRole(request), RolePermissionOutsideNamespaceException.class,
                    CoreExceptionCodes.Model.Role.PERMISSION_OUTSIDE_NAMESPACE,
                    Map.of("namespace", ROLE_NAMESPACE, "permissions", ROLES));
            assertNothingSaved();
            verify(permissionService).getNamespacePermissions(ROLE_NAMESPACE);
        }

        private Role captureSavedRole() {
            ArgumentCaptor<Role> captor = ArgumentCaptor.forClass(Role.class);
            verify(roleRepository).save(captor.capture());
            return captor.getValue();
        }

        private void assertNothingSaved() {
            verify(roleRepository, never()).save(any());
            verifyNoInteractions(roleMapper);
        }
    }

    @Nested
    class UpdateRole {

        @Test
        void updateRole_shouldApplyTheRequestToTheExistingRoleWithoutAnExplicitSave_whenRequestIsValid() {
            Role custom = role(ROLE_NAME, USERS);
            RoleUpdateRequestDTO request = updateRequest(ROLES);
            mockExisting(custom);
            mockCatalog(USERS, ROLES);
            mockScopePermissions(USERS, ROLES);
            RoleResponseDTO response = new RoleResponseDTO();
            when(roleMapper.toResponse(custom)).thenReturn(response);
            when(userRepository.countByRolesUuidAndDeletedOnIsNull(custom.getUuid())).thenReturn(4L);

            assertThat(roleService.updateRole(custom.getUuid(), request)).isSameAs(response);

            assertThat(response.getUserCount()).isEqualTo(4L);
            verify(roleMapper).updateEntity(request, custom);
            verify(permissionService).getNamespacePermissions(ROLE_NAMESPACE);
            verify(roleRepository, never()).save(any());
        }

        @Test
        void updateRole_shouldAllowKeepingTheSameNames_whenTheOnlyRoleWithThoseNamesIsTheRoleItself() {
            Role custom = role(ROLE_NAME, USERS);
            RoleUpdateRequestDTO request = updateRequest(USERS);
            mockExisting(custom);
            mockCatalog(USERS);
            mockScopePermissions(USERS);
            when(roleRepository.findByTranslatedName(any(Language.class), anyString())).thenReturn(Optional.of(custom));
            when(roleMapper.toResponse(custom)).thenReturn(new RoleResponseDTO());

            roleService.updateRole(custom.getUuid(), request);

            verify(roleMapper).updateEntity(request, custom);
        }

        @Test
        void updateRole_shouldThrowRoleAlreadyExistsException_whenAnotherRoleHasTheSameNameInALanguage() {
            Role custom = role(ROLE_NAME, USERS);
            RoleUpdateRequestDTO request = updateRequest(USERS);
            mockExisting(custom);
            mockCatalog(USERS);
            mockScopePermissions(USERS);
            when(roleRepository.findByTranslatedName(Language.EN, ROLE_NAME)).thenReturn(Optional.of(role("other")));

            assertError(() -> roleService.updateRole(custom.getUuid(), request), RoleAlreadyExistsException.class,
                    CoreExceptionCodes.Model.Role.ALREADY_EXISTS, Map.of("name", ROLE_NAME, "language", "en"));
            verifyNoInteractions(roleMapper);
        }

        @Test
        void updateRole_shouldThrowInvalidRoleTranslationsException_whenALanguageIsMissing() {
            Role custom = role(ROLE_NAME, USERS);
            RoleUpdateRequestDTO request = updateRequest(List.of(translation(LanguageDTO.IT, ROLE_NAME_IT)), USERS);
            mockExisting(custom);

            assertError(() -> roleService.updateRole(custom.getUuid(), request), InvalidRoleTranslationsException.class,
                    CoreExceptionCodes.Model.Role.TRANSLATIONS_MISSING, Map.of("languages", "en"));
            verifyNoInteractions(roleMapper);
        }

        @Test
        void updateRole_shouldThrowUnknownPermissionException_whenAPermissionIsNotInTheCatalog() {
            Role custom = role(ROLE_NAME, USERS);
            RoleUpdateRequestDTO request = updateRequest("REMOVED");
            mockExisting(custom);
            mockCatalog(USERS);

            assertError(() -> roleService.updateRole(custom.getUuid(), request), UnknownPermissionException.class,
                    CoreExceptionCodes.Model.Role.UNKNOWN_PERMISSION, Map.of("permissions", "REMOVED"));
            verifyNoInteractions(roleMapper);
        }

        @Test
        void updateRole_shouldThrowRolePermissionOutsideNamespaceException_whenAPermissionIsOutsideTheScopeOfTheRole() {
            Role custom = roleInNamespace(USERS_NAMESPACE, ROLE_NAME, USERS);
            RoleUpdateRequestDTO request = updateRequest(USERS, ROLES);
            mockExisting(custom);
            mockCatalog(USERS, ROLES);
            when(permissionService.getNamespacePermissions(USERS_NAMESPACE)).thenReturn(Set.of(USERS));

            assertError(() -> roleService.updateRole(custom.getUuid(), request), RolePermissionOutsideNamespaceException.class,
                    CoreExceptionCodes.Model.Role.PERMISSION_OUTSIDE_NAMESPACE,
                    Map.of("namespace", USERS_NAMESPACE, "permissions", ROLES));
            verify(permissionService).getNamespacePermissions(USERS_NAMESPACE);
            verifyNoInteractions(roleMapper);
        }

        @Test
        void updateRole_shouldThrowSystemRoleNotEditableException_whenRoleIsASystemRole() {
            Role admin = adminRole();
            mockExisting(admin);
            RoleUpdateRequestDTO request = updateRequest(USERS);

            assertError(() -> roleService.updateRole(admin.getUuid(), request), SystemRoleNotEditableException.class,
                    CoreExceptionCodes.Model.Role.SYSTEM_NOT_EDITABLE, Map.of());
            verifyNoInteractions(roleMapper, permissionService);
        }

        @Test
        void updateRole_shouldThrowRoleNotFoundException_whenRoleDoesNotExist() {
            when(roleRepository.findByUuid(UNKNOWN_UUID)).thenReturn(Optional.empty());
            RoleUpdateRequestDTO request = updateRequest(USERS);

            assertThatThrownBy(() -> roleService.updateRole(UNKNOWN_UUID, request))
                    .isInstanceOf(RoleNotFoundException.class);
            verifyNoInteractions(roleMapper, permissionService);
        }
    }

    @Nested
    class DeleteRole {

        @Test
        void deleteRole_shouldDeleteTheRole_whenItIsACustomRoleNotAssignedToActiveUsers() {
            Role custom = role(ROLE_NAME, USERS);
            mockExisting(custom);
            when(userRepository.existsByRolesUuidAndDeletedOnIsNull(custom.getUuid())).thenReturn(false);

            roleService.deleteRole(custom.getUuid());

            verify(userRepository).existsByRolesUuidAndDeletedOnIsNull(custom.getUuid());
            verify(roleRepository).delete(custom);
        }

        @Test
        void deleteRole_shouldThrowRoleInUseException_whenRoleIsAssignedToAnActiveUser() {
            Role custom = role(ROLE_NAME, USERS);
            mockExisting(custom);
            when(userRepository.existsByRolesUuidAndDeletedOnIsNull(custom.getUuid())).thenReturn(true);

            assertError(() -> roleService.deleteRole(custom.getUuid()), RoleInUseException.class,
                    CoreExceptionCodes.Model.Role.IN_USE, Map.of());
            verify(roleRepository, never()).delete(any());
        }

        @Test
        void deleteRole_shouldThrowSystemRoleNotEditableException_whenRoleIsASystemRole() {
            Role usersSystem = systemRole(USERS_NAMESPACE);
            mockExisting(usersSystem);

            assertError(() -> roleService.deleteRole(usersSystem.getUuid()), SystemRoleNotEditableException.class,
                    CoreExceptionCodes.Model.Role.SYSTEM_NOT_EDITABLE, Map.of());
            verify(roleRepository, never()).delete(any());
            verifyNoInteractions(userRepository);
        }

        @Test
        void deleteRole_shouldThrowRoleNotFoundException_whenRoleDoesNotExist() {
            when(roleRepository.findByUuid(UNKNOWN_UUID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> roleService.deleteRole(UNKNOWN_UUID)).isInstanceOf(RoleNotFoundException.class);
            verify(roleRepository, never()).delete(any());
            verifyNoInteractions(userRepository);
        }
    }

    private void mockExisting(Role role) {
        when(roleRepository.findByUuid(role.getUuid())).thenReturn(Optional.of(role));
    }

    private void mockCatalog(String... permissions) {
        when(permissionService.getAvailablePermissions()).thenReturn(Set.of(permissions));
    }

    private void mockNamespaceExists() {
        when(permissionService.hasNamespace(ROLE_NAMESPACE)).thenReturn(true);
    }

    private void mockScopePermissions(String... permissions) {
        when(permissionService.getNamespacePermissions(ROLE_NAMESPACE)).thenReturn(Set.of(permissions));
    }

    private void mockToResponse(Role... roles) {
        for (Role role : roles) {
            when(roleMapper.toResponse(role)).thenReturn(new RoleResponseDTO()
                    .id(role.getUuid())
                    .system(role.isSystem())
                    .permissions(new LinkedHashSet<>(role.getPermissions())));
        }
    }

    private static RoleCreateRequestDTO createRequest(String... permissions) {
        return createRequest(defaultTranslations(), permissions);
    }

    private static RoleCreateRequestDTO createRequest(List<RoleTranslationDTO> translations, String... permissions) {
        return new RoleCreateRequestDTO()
                .namespace(ROLE_NAMESPACE)
                .translations(new ArrayList<>(translations))
                .permissions(new LinkedHashSet<>(List.of(permissions)));
    }

    private static RoleUpdateRequestDTO updateRequest(String... permissions) {
        return updateRequest(defaultTranslations(), permissions);
    }

    private static RoleUpdateRequestDTO updateRequest(List<RoleTranslationDTO> translations, String... permissions) {
        return new RoleUpdateRequestDTO()
                .translations(new ArrayList<>(translations))
                .permissions(new LinkedHashSet<>(List.of(permissions)));
    }

    private static List<RoleTranslationDTO> defaultTranslations() {
        return List.of(translation(LanguageDTO.EN, ROLE_NAME), translation(LanguageDTO.IT, ROLE_NAME_IT));
    }

    private static RoleTranslationDTO translation(LanguageDTO language, String name) {
        return new RoleTranslationDTO().language(language).name(name).description("description-" + name);
    }

    private static void assertError(ThrowingCallable call, Class<? extends ApplicationException> type,
                                    String errorCode, Map<String, Object> params) {
        assertThatThrownBy(call).isInstanceOfSatisfying(type, ex -> {
            assertThat(ex.getErrorCode()).isEqualTo(errorCode);
            assertThat(ex.getParams()).isEqualTo(params);
        });
    }
}
