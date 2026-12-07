package com.marcoaga02.modularhub.core.domain.service;

import com.marcoaga02.modularhub.core.api.dto.RoleRequestDTO;
import com.marcoaga02.modularhub.core.api.dto.RoleResponseDTO;
import com.marcoaga02.modularhub.core.api.dto.RoleSummaryDTO;
import com.marcoaga02.modularhub.core.api.exception.ApplicationException;
import com.marcoaga02.modularhub.core.api.exception.CoreExceptionCodes;
import com.marcoaga02.modularhub.core.api.exception.role.ReservedRoleNameException;
import com.marcoaga02.modularhub.core.api.exception.role.RoleAlreadyExistsException;
import com.marcoaga02.modularhub.core.api.exception.role.RoleInUseException;
import com.marcoaga02.modularhub.core.api.exception.role.RoleNotFoundException;
import com.marcoaga02.modularhub.core.api.exception.role.SystemRoleNotEditableException;
import com.marcoaga02.modularhub.core.api.exception.role.UnknownPermissionException;
import com.marcoaga02.modularhub.core.api.mapper.RoleMapper;
import com.marcoaga02.modularhub.core.domain.model.Role;
import com.marcoaga02.modularhub.core.domain.repository.RoleRepository;
import com.marcoaga02.modularhub.core.domain.repository.UserRepository;
import com.marcoaga02.modularhub.core.util.constant.SecurityConstants;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static com.marcoaga02.modularhub.fixture.UserFixtures.adminRole;
import static com.marcoaga02.modularhub.fixture.UserFixtures.role;
import static com.marcoaga02.modularhub.fixture.UserFixtures.systemRole;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RoleServiceTest {

    private static final String UNKNOWN_UUID = "unknown-uuid";
    private static final String ROLE_NAME = "Operators";
    private static final String DESCRIPTION = "Day to day operators";
    private static final String USERS = "USER_MANAGEMENT";
    private static final String ROLES = "ROLE_MANAGEMENT";
    private static final String USERS_NAMESPACE = "USERS_NAMESPACE";

    @Mock
    private RoleRepository roleRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private RoleMapper roleMapper;

    @Mock
    private PermissionService permissionService;

    @InjectMocks
    private RoleService roleService;

    @Nested
    class GetAssignableRoles {

        @Test
        void getAssignableRoles_shouldReturnSystemRolesFirstThenCustomRolesByNameIgnoringCase() {
            Role zeta = role("zeta");
            Role admin = adminRole();
            Role alpha = role("Alpha");
            when(roleRepository.findAll()).thenReturn(List.of(zeta, admin, alpha));
            mockToSummary(zeta, admin, alpha);

            assertThat(roleService.getAssignableRoles())
                    .extracting(RoleSummaryDTO::getName)
                    .containsExactly(admin.getName(), "Alpha", "zeta");
            verify(roleRepository).findAll();
            verify(roleMapper).toSummary(zeta);
            verify(roleMapper).toSummary(admin);
            verify(roleMapper).toSummary(alpha);
        }

        @Test
        void getAssignableRoles_shouldReturnEmptyList_whenNoRoleExists() {
            when(roleRepository.findAll()).thenReturn(List.of());

            assertThat(roleService.getAssignableRoles()).isEmpty();
            verify(roleRepository).findAll();
        }

        private void mockToSummary(Role... roles) {
            for (Role role : roles) {
                when(roleMapper.toSummary(role)).thenReturn(new RoleSummaryDTO().id(role.getUuid()).name(role.getName()));
            }
        }
    }

    @Nested
    class GetAllRoles {

        @Test
        void getAllRoles_shouldReturnSystemRolesFirstThenCustomRolesByNameIgnoringCase() {
            Role zeta = role("zeta");
            Role usersSystem = systemRole(USERS_NAMESPACE);
            Role alpha = role("Alpha");
            when(roleRepository.findAll()).thenReturn(List.of(zeta, usersSystem, alpha));
            mockToResponse(zeta, usersSystem, alpha);

            assertThat(roleService.getAllRoles())
                    .extracting(RoleResponseDTO::getName)
                    .containsExactly(usersSystem.getName(), "Alpha", "zeta");
            verify(roleRepository).findAll();
        }

        @Test
        void getAllRoles_shouldComputePermissionsOfSystemRolesAndKeepStoredOnesOfCustomRoles() {
            Role admin = adminRole();
            Role custom = role(ROLE_NAME, USERS);
            when(roleRepository.findAll()).thenReturn(List.of(custom, admin));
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
            when(roleRepository.findAll()).thenReturn(List.of());

            assertThat(roleService.getAllRoles()).isEmpty();
            verifyNoInteractions(roleMapper, permissionService);
        }
    }

    @Nested
    class GetRoleByUuid {

        @Test
        void getRoleByUuid_shouldReturnTheRoleWithItsStoredPermissions_whenCustomRoleExists() {
            Role custom = role(ROLE_NAME, USERS);
            when(roleRepository.findByUuid(custom.getUuid())).thenReturn(Optional.of(custom));
            mockToResponse(custom);

            RoleResponseDTO response = roleService.getRoleByUuid(custom.getUuid());

            assertThat(response)
                    .extracting(RoleResponseDTO::getId, RoleResponseDTO::getName, RoleResponseDTO::getPermissions)
                    .containsExactly(custom.getUuid(), ROLE_NAME, Set.of(USERS));
            verify(roleMapper).toResponse(custom);
            verifyNoInteractions(permissionService);
        }

        @Test
        void getRoleByUuid_shouldReturnThePermissionsOfTheProvider_whenRoleIsASystemRole() {
            Role usersSystem = systemRole(USERS_NAMESPACE);
            when(roleRepository.findByUuid(usersSystem.getUuid())).thenReturn(Optional.of(usersSystem));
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
            verifyNoInteractions(roleMapper, permissionService);
        }
    }

    @Nested
    class CreateRole {

        @Test
        void createRole_shouldSaveANewCustomRoleAndReturnIt_whenRequestIsValid() {
            RoleRequestDTO request = request(ROLE_NAME, USERS);
            mockCatalog(USERS);
            when(roleRepository.findByNameIgnoreCase(ROLE_NAME)).thenReturn(Optional.empty());
            when(roleRepository.save(any(Role.class))).then(returnsFirstArg());
            RoleResponseDTO response = new RoleResponseDTO().name(ROLE_NAME);
            when(roleMapper.toResponse(any(Role.class))).thenReturn(response);

            assertThat(roleService.createRole(request)).isSameAs(response);

            Role saved = captureSavedRole();
            assertThat(saved.isSystem()).isFalse();
            verify(roleMapper).updateEntity(request, saved);
            verify(roleMapper).toResponse(saved);
            verify(roleRepository).findByNameIgnoreCase(ROLE_NAME);
        }

        @Test
        void createRole_shouldStripTheNameBeforeValidatingAndSaving() {
            RoleRequestDTO request = request("  " + ROLE_NAME + " ", USERS);
            mockCatalog(USERS);
            when(roleRepository.findByNameIgnoreCase(ROLE_NAME)).thenReturn(Optional.empty());
            when(roleRepository.save(any(Role.class))).then(returnsFirstArg());

            roleService.createRole(request);

            assertThat(request.getName()).isEqualTo(ROLE_NAME);
            verify(roleRepository).findByNameIgnoreCase(ROLE_NAME);
        }

        @Test
        void createRole_shouldAcceptTheSystemPrefix_whenItIsNotAtTheStartOfTheName() {
            RoleRequestDTO request = request("MY_" + SecurityConstants.SYSTEM_ROLE_NAME_PREFIX + "ROLE", USERS);
            mockCatalog(USERS);
            when(roleRepository.save(any(Role.class))).then(returnsFirstArg());

            roleService.createRole(request);

            verify(roleRepository).save(any(Role.class));
        }

        @ParameterizedTest
        @ValueSource(strings = {"SYSTEM_ADMIN", "system_admin", "System_Custom", "  SYSTEM_PADDED"})
        void createRole_shouldThrowReservedRoleNameException_whenNameStartsWithTheSystemPrefixIgnoringCase(String name) {
            RoleRequestDTO request = request(name, USERS);

            assertError(() -> roleService.createRole(request), ReservedRoleNameException.class,
                    CoreExceptionCodes.Model.Role.RESERVED_NAME,
                    Map.of("prefix", SecurityConstants.SYSTEM_ROLE_NAME_PREFIX));
            assertNothingSaved();
        }

        @Test
        void createRole_shouldThrowUnknownPermissionExceptionListingTheUnknownOnes_whenAPermissionIsNotInTheCatalog() {
            RoleRequestDTO request = request(ROLE_NAME, USERS, "REMOVED", "TYPO");
            mockCatalog(USERS, ROLES);

            assertError(() -> roleService.createRole(request), UnknownPermissionException.class,
                    CoreExceptionCodes.Model.Role.UNKNOWN_PERMISSION, Map.of("permissions", "REMOVED, TYPO"));
            assertNothingSaved();
        }

        @Test
        void createRole_shouldThrowRoleAlreadyExistsException_whenAnotherRoleHasTheSameName() {
            RoleRequestDTO request = request(ROLE_NAME, USERS);
            mockCatalog(USERS);
            when(roleRepository.findByNameIgnoreCase(ROLE_NAME)).thenReturn(Optional.of(role(ROLE_NAME.toUpperCase())));

            assertError(() -> roleService.createRole(request), RoleAlreadyExistsException.class,
                    CoreExceptionCodes.Model.Role.ALREADY_EXISTS, Map.of("name", ROLE_NAME));
            assertNothingSaved();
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
            RoleRequestDTO request = request(" Supervisors ", ROLES);
            mockExisting(custom);
            mockCatalog(USERS, ROLES);
            when(roleRepository.findByNameIgnoreCase("Supervisors")).thenReturn(Optional.empty());
            RoleResponseDTO response = new RoleResponseDTO().name("Supervisors");
            when(roleMapper.toResponse(custom)).thenReturn(response);

            assertThat(roleService.updateRole(custom.getUuid(), request)).isSameAs(response);

            assertThat(request.getName()).isEqualTo("Supervisors");
            verify(roleMapper).updateEntity(request, custom);
            verify(roleRepository, never()).save(any());
        }

        @Test
        void updateRole_shouldAllowKeepingTheSameName_whenTheOnlyRoleWithThatNameIsTheRoleItself() {
            Role custom = role(ROLE_NAME, USERS);
            RoleRequestDTO request = request(ROLE_NAME.toLowerCase(), USERS);
            mockExisting(custom);
            mockCatalog(USERS);
            when(roleRepository.findByNameIgnoreCase(ROLE_NAME.toLowerCase())).thenReturn(Optional.of(custom));

            roleService.updateRole(custom.getUuid(), request);

            verify(roleMapper).updateEntity(request, custom);
        }

        @Test
        void updateRole_shouldThrowRoleAlreadyExistsException_whenAnotherRoleHasTheSameName() {
            Role custom = role(ROLE_NAME, USERS);
            RoleRequestDTO request = request("Supervisors", USERS);
            mockExisting(custom);
            mockCatalog(USERS);
            when(roleRepository.findByNameIgnoreCase("Supervisors")).thenReturn(Optional.of(role("Supervisors")));

            assertError(() -> roleService.updateRole(custom.getUuid(), request), RoleAlreadyExistsException.class,
                    CoreExceptionCodes.Model.Role.ALREADY_EXISTS, Map.of("name", "Supervisors"));
            verifyNoInteractions(roleMapper);
        }

        @Test
        void updateRole_shouldThrowReservedRoleNameException_whenNewNameStartsWithTheSystemPrefix() {
            Role custom = role(ROLE_NAME, USERS);
            RoleRequestDTO request = request("system_" + ROLE_NAME, USERS);
            mockExisting(custom);

            assertError(() -> roleService.updateRole(custom.getUuid(), request), ReservedRoleNameException.class,
                    CoreExceptionCodes.Model.Role.RESERVED_NAME,
                    Map.of("prefix", SecurityConstants.SYSTEM_ROLE_NAME_PREFIX));
            verifyNoInteractions(roleMapper);
        }

        @Test
        void updateRole_shouldThrowUnknownPermissionException_whenAPermissionIsNotInTheCatalog() {
            Role custom = role(ROLE_NAME, USERS);
            RoleRequestDTO request = request(ROLE_NAME, "REMOVED");
            mockExisting(custom);
            mockCatalog(USERS);

            assertError(() -> roleService.updateRole(custom.getUuid(), request), UnknownPermissionException.class,
                    CoreExceptionCodes.Model.Role.UNKNOWN_PERMISSION, Map.of("permissions", "REMOVED"));
            verifyNoInteractions(roleMapper);
        }

        @Test
        void updateRole_shouldThrowSystemRoleNotEditableException_whenRoleIsASystemRole() {
            Role admin = adminRole();
            mockExisting(admin);
            RoleRequestDTO request = request(ROLE_NAME, USERS);

            assertError(() -> roleService.updateRole(admin.getUuid(), request), SystemRoleNotEditableException.class,
                    CoreExceptionCodes.Model.Role.SYSTEM_NOT_EDITABLE, Map.of("name", admin.getName()));
            verifyNoInteractions(roleMapper, permissionService);
        }

        @Test
        void updateRole_shouldThrowRoleNotFoundException_whenRoleDoesNotExist() {
            when(roleRepository.findByUuid(UNKNOWN_UUID)).thenReturn(Optional.empty());
            RoleRequestDTO request = request(ROLE_NAME, USERS);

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
                    CoreExceptionCodes.Model.Role.IN_USE, Map.of("name", ROLE_NAME));
            verify(roleRepository, never()).delete(any());
        }

        @Test
        void deleteRole_shouldThrowSystemRoleNotEditableException_whenRoleIsASystemRole() {
            Role usersSystem = systemRole(USERS_NAMESPACE);
            mockExisting(usersSystem);

            assertError(() -> roleService.deleteRole(usersSystem.getUuid()), SystemRoleNotEditableException.class,
                    CoreExceptionCodes.Model.Role.SYSTEM_NOT_EDITABLE, Map.of("name", usersSystem.getName()));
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

    private void mockToResponse(Role... roles) {
        for (Role role : roles) {
            when(roleMapper.toResponse(role)).thenReturn(new RoleResponseDTO()
                    .id(role.getUuid())
                    .name(role.getName())
                    .system(role.isSystem())
                    .permissions(new LinkedHashSet<>(role.getPermissions())));
        }
    }

    private static RoleRequestDTO request(String name, String... permissions) {
        return new RoleRequestDTO()
                .name(name)
                .description(DESCRIPTION)
                .permissions(new LinkedHashSet<>(List.of(permissions)));
    }

    private static void assertError(ThrowingCallable call, Class<? extends ApplicationException> type,
                                    String errorCode, Map<String, Object> params) {
        assertThatThrownBy(call).isInstanceOfSatisfying(type, ex -> {
            assertThat(ex.getErrorCode()).isEqualTo(errorCode);
            assertThat(ex.getParams()).isEqualTo(params);
        });
    }
}
