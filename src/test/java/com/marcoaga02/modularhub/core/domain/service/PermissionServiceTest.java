package com.marcoaga02.modularhub.core.domain.service;

import com.marcoaga02.modularhub.core.PermissionProvider;
import com.marcoaga02.modularhub.core.api.dto.PermissionGroupDTO;
import com.marcoaga02.modularhub.core.domain.repository.UserRepository;
import com.marcoaga02.modularhub.core.domain.repository.UserRolePermission;
import com.marcoaga02.modularhub.core.util.constant.CorePermissions;
import com.marcoaga02.modularhub.core.util.constant.SecurityConstants;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.quality.Strictness;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.withSettings;

@ExtendWith(MockitoExtension.class)
class PermissionServiceTest {

    private static final String IDENTITY_ID = "identity-id";
    private static final String USERS_NAMESPACE = "USERS_NAMESPACE";
    private static final String REPORTS_NAMESPACE = "REPORTS_NAMESPACE";
    private static final String AUDIT_NAMESPACE = "AUDIT_NAMESPACE";
    private static final String USERS = USERS_NAMESPACE + ":USERS";
    private static final String EXPORT = USERS_NAMESPACE + ":EXPORT";
    private static final String REPORTS = REPORTS_NAMESPACE + ":REPORTS";
    private static final String AUDIT = AUDIT_NAMESPACE + ":AUDIT";

    @Mock
    private UserRepository userRepository;

    private PermissionService permissionService;

    @BeforeEach
    void setUp() {
        permissionService = new PermissionService(
                List.of(provider(USERS_NAMESPACE, USERS, EXPORT), provider(REPORTS_NAMESPACE, REPORTS),
                        provider(AUDIT_NAMESPACE, AUDIT)),
                userRepository);
    }

    @Nested
    class Constructor {

        @Test
        void constructor_shouldAcceptTheProviders_whenNamespacesAndPermissionsAreConsistent() {
            List<PermissionProvider> providers = List.of(provider(USERS_NAMESPACE, USERS, EXPORT), provider(AUDIT_NAMESPACE, AUDIT));

            assertThatCode(() -> new PermissionService(providers, userRepository)).doesNotThrowAnyException();
        }

        @Test
        void constructor_shouldThrowIllegalStateException_whenTwoProvidersHaveTheSameNamespace() {
            List<PermissionProvider> providers = List.of(provider(USERS_NAMESPACE, USERS), provider(USERS_NAMESPACE, EXPORT));

            assertThatThrownBy(() -> new PermissionService(providers, userRepository))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining(USERS_NAMESPACE);
        }

        @ParameterizedTest
        @ValueSource(strings = {"USERS", "AUDIT_NAMESPACE:USERS", "USERS_NAMESPACE_USERS", "USERS_NAMESPACE_OTHER:USERS"})
        void constructor_shouldThrowIllegalStateException_whenAPermissionDoesNotStartWithTheNamespaceOfItsProvider(String permission) {
            List<PermissionProvider> providers = List.of(provider(USERS_NAMESPACE, USERS, permission));

            assertThatThrownBy(() -> new PermissionService(providers, userRepository))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContainingAll("'" + permission + "'", USERS_NAMESPACE);
        }
    }

    @Nested
    class GetAvailablePermissions {

        @Test
        void getAvailablePermissions_shouldReturnSortedPermissionsOfAllProviders() {
            assertThat(permissionService.getAvailablePermissions()).containsExactly(AUDIT, REPORTS, EXPORT, USERS);
        }

        @Test
        void getAvailablePermissions_shouldReturnUnmodifiableSet() {
            Set<String> available = permissionService.getAvailablePermissions();

            assertThatThrownBy(() -> available.add("OTHER")).isInstanceOf(UnsupportedOperationException.class);
        }
    }

    @Nested
    class GetPermissionCatalog {

        @Test
        void getPermissionCatalog_shouldPutTheCoreFirstThenTheOtherProvidersByNamespace() {
            PermissionService service = new PermissionService(
                    List.of(provider(USERS_NAMESPACE, USERS), provider(CorePermissions.NAMESPACE, CorePermissions.ROLE_MANAGEMENT),
                            provider(AUDIT_NAMESPACE, AUDIT)),
                    userRepository);

            assertThat(service.getPermissionCatalog())
                    .extracting(PermissionGroupDTO::getNamespace)
                    .containsExactly(CorePermissions.NAMESPACE, AUDIT_NAMESPACE, USERS_NAMESPACE);
        }

        @Test
        void getPermissionCatalog_shouldKeepThePermissionsOfEachProviderInTheDeclaredOrder() {
            assertThat(permissionService.getPermissionCatalog())
                    .filteredOn(group -> group.getNamespace().equals(USERS_NAMESPACE))
                    .singleElement()
                    .extracting(PermissionGroupDTO::getPermissions)
                    .isEqualTo(List.of(USERS, EXPORT));
        }

        @Test
        void getPermissionCatalog_shouldReturnOneGroupPerProvider() {
            assertThat(permissionService.getPermissionCatalog())
                    .extracting(PermissionGroupDTO::getNamespace, PermissionGroupDTO::getPermissions)
                    .containsExactly(
                            tuple(AUDIT_NAMESPACE, List.of(AUDIT)),
                            tuple(REPORTS_NAMESPACE, List.of(REPORTS)),
                            tuple(USERS_NAMESPACE, List.of(USERS, EXPORT)));
        }

        @Test
        void getPermissionCatalog_shouldExposeTheIconOfEachProvider() {
            assertThat(permissionService.getPermissionCatalog())
                    .extracting(PermissionGroupDTO::getNamespace, PermissionGroupDTO::getIcon)
                    .containsExactly(
                            tuple(AUDIT_NAMESPACE, icon(AUDIT_NAMESPACE)),
                            tuple(REPORTS_NAMESPACE, icon(REPORTS_NAMESPACE)),
                            tuple(USERS_NAMESPACE, icon(USERS_NAMESPACE)));
        }

        @Test
        void getPermissionCatalog_shouldReturnEmptyList_whenThereAreNoProviders() {
            PermissionService service = new PermissionService(List.of(), userRepository);

            assertThat(service.getPermissionCatalog()).isEmpty();
        }
    }

    @Nested
    class HasNamespace {

        @Test
        void hasNamespace_shouldReturnTrue_whenAProviderDeclaresTheNamespace() {
            assertThat(permissionService.hasNamespace(REPORTS_NAMESPACE)).isTrue();
        }

        @Test
        void hasNamespace_shouldReturnFalse_whenNoProviderDeclaresTheNamespace() {
            assertThat(permissionService.hasNamespace("REMOVED_NAMESPACE")).isFalse();
        }
    }

    @Nested
    class GetNamespacePermissions {

        @Test
        void getNamespacePermissions_shouldReturnThePermissionsOfTheProviderInTheDeclaredOrder() {
            assertThat(permissionService.getNamespacePermissions(USERS_NAMESPACE)).containsExactly(USERS, EXPORT);
        }

        @Test
        void getNamespacePermissions_shouldReturnEmpty_whenNoProviderDeclaresTheNamespace() {
            assertThat(permissionService.getNamespacePermissions("REMOVED_NAMESPACE")).isEmpty();
        }

        @Test
        void getNamespacePermissions_shouldReturnUnmodifiableSet() {
            Set<String> permissions = permissionService.getNamespacePermissions(USERS_NAMESPACE);

            assertThatThrownBy(() -> permissions.add("OTHER")).isInstanceOf(UnsupportedOperationException.class);
        }
    }

    @Nested
    class GetSystemRolePermissions {

        @Test
        void getSystemRolePermissions_shouldReturnTheWholeCatalog_whenRoleIsAdmin() {
            assertThat(permissionService.getSystemRolePermissions(SecurityConstants.ADMIN_ROLE_CODE))
                    .containsExactly(AUDIT, REPORTS, EXPORT, USERS);
        }

        @Test
        void getSystemRolePermissions_shouldReturnTheProviderPermissionsInTheDeclaredOrder_whenCodeIsANamespace() {
            assertThat(permissionService.getSystemRolePermissions(USERS_NAMESPACE)).containsExactly(USERS, EXPORT);
        }

        @Test
        void getSystemRolePermissions_shouldReturnUnmodifiableSet_whenCodeIsANamespace() {
            Set<String> permissions = permissionService.getSystemRolePermissions(USERS_NAMESPACE);

            assertThatThrownBy(() -> permissions.add("OTHER")).isInstanceOf(UnsupportedOperationException.class);
        }

        @Test
        void getSystemRolePermissions_shouldReturnEmpty_whenNoProviderHasThatNamespace() {
            assertThat(permissionService.getSystemRolePermissions("REMOVED_NAMESPACE")).isEmpty();
        }

        @Test
        void getSystemRolePermissions_shouldReturnEmpty_whenCodeIsNull() {
            assertThat(permissionService.getSystemRolePermissions(null)).isEmpty();
        }
    }

    @Nested
    class GetEffectivePermissions {

        @Test
        void getEffectivePermissions_shouldReturnUnionOfTheRolesPermissions_whenUserHasCustomRoles() {
            when(userRepository.findActiveRolePermissionsByIdentityId(IDENTITY_ID))
                    .thenReturn(List.of(custom(USERS), custom(REPORTS), custom(USERS)));

            assertThat(permissionService.getEffectivePermissions(IDENTITY_ID)).containsExactly(REPORTS, USERS);
            verify(userRepository).findActiveRolePermissionsByIdentityId(IDENTITY_ID);
        }

        @Test
        void getEffectivePermissions_shouldDropPermissionsNoLongerDeclaredByProviders() {
            when(userRepository.findActiveRolePermissionsByIdentityId(IDENTITY_ID))
                    .thenReturn(List.of(custom(USERS), custom("REMOVED_MODULE")));

            assertThat(permissionService.getEffectivePermissions(IDENTITY_ID)).containsExactly(USERS);
        }

        @Test
        void getEffectivePermissions_shouldIgnoreRolesWithoutPermissions() {
            when(userRepository.findActiveRolePermissionsByIdentityId(IDENTITY_ID))
                    .thenReturn(List.of(custom(null), custom(AUDIT)));

            assertThat(permissionService.getEffectivePermissions(IDENTITY_ID)).containsExactly(AUDIT);
        }

        @Test
        void getEffectivePermissions_shouldReturnEveryAvailablePermission_whenUserHasTheAdminRole() {
            when(userRepository.findActiveRolePermissionsByIdentityId(IDENTITY_ID))
                    .thenReturn(List.of(custom(USERS), system(SecurityConstants.ADMIN_ROLE_CODE)));

            assertThat(permissionService.getEffectivePermissions(IDENTITY_ID)).containsExactly(AUDIT, REPORTS, EXPORT, USERS);
        }

        @Test
        void getEffectivePermissions_shouldReturnOnlyTheProviderPermissions_whenUserHasTheSystemRoleOfAProvider() {
            when(userRepository.findActiveRolePermissionsByIdentityId(IDENTITY_ID))
                    .thenReturn(List.of(system(USERS_NAMESPACE)));

            assertThat(permissionService.getEffectivePermissions(IDENTITY_ID)).containsExactly(EXPORT, USERS);
        }

        @Test
        void getEffectivePermissions_shouldMergeSystemAndCustomRoles_whenUserHasBoth() {
            when(userRepository.findActiveRolePermissionsByIdentityId(IDENTITY_ID))
                    .thenReturn(List.of(system(REPORTS_NAMESPACE), custom(AUDIT)));

            assertThat(permissionService.getEffectivePermissions(IDENTITY_ID)).containsExactly(AUDIT, REPORTS);
        }

        @Test
        void getEffectivePermissions_shouldIgnoreStoredPermissionsOfASystemRole() {
            when(userRepository.findActiveRolePermissionsByIdentityId(IDENTITY_ID))
                    .thenReturn(List.of(new UserRolePermission(REPORTS_NAMESPACE, AUDIT)));

            assertThat(permissionService.getEffectivePermissions(IDENTITY_ID)).containsExactly(REPORTS);
        }

        @Test
        void getEffectivePermissions_shouldGrantNothing_whenSystemRoleHasNoMatchingProvider() {
            when(userRepository.findActiveRolePermissionsByIdentityId(IDENTITY_ID))
                    .thenReturn(List.of(system("REMOVED_NAMESPACE")));

            assertThat(permissionService.getEffectivePermissions(IDENTITY_ID)).isEmpty();
        }

        @Test
        void getEffectivePermissions_shouldReturnEmpty_whenRepositoryReturnsNoRows() {
            when(userRepository.findActiveRolePermissionsByIdentityId(IDENTITY_ID)).thenReturn(List.of());

            assertThat(permissionService.getEffectivePermissions(IDENTITY_ID)).isEmpty();
        }

        @Test
        void getEffectivePermissions_shouldReturnUnmodifiableSet() {
            when(userRepository.findActiveRolePermissionsByIdentityId(IDENTITY_ID)).thenReturn(List.of(system(USERS_NAMESPACE)));

            Set<String> permissions = permissionService.getEffectivePermissions(IDENTITY_ID);

            assertThatThrownBy(() -> permissions.add("OTHER")).isInstanceOf(UnsupportedOperationException.class);
        }

        private static UserRolePermission custom(String permission) {
            return new UserRolePermission(null, permission);
        }

        private static UserRolePermission system(String code) {
            return new UserRolePermission(code, null);
        }
    }

    private static String icon(String namespace) {
        return "pi pi-" + namespace;
    }

    private static PermissionProvider provider(String namespace, String... permissions) {
        PermissionProvider provider = mock(PermissionProvider.class, withSettings().strictness(Strictness.LENIENT));
        when(provider.getNamespace()).thenReturn(namespace);
        when(provider.getIcon()).thenReturn(icon(namespace));
        when(provider.getPermissions()).thenReturn(List.of(permissions));
        return provider;
    }
}
