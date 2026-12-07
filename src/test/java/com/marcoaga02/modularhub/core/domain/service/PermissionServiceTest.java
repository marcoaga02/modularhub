package com.marcoaga02.modularhub.core.domain.service;

import com.marcoaga02.modularhub.core.PermissionProvider;
import com.marcoaga02.modularhub.core.domain.repository.UserRepository;
import com.marcoaga02.modularhub.core.domain.repository.UserRolePermission;
import com.marcoaga02.modularhub.core.util.constant.SecurityConstants;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.quality.Strictness;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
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
    private static final String USERS = "USER_MANAGEMENT";
    private static final String REPORTS = "REPORTS";
    private static final String AUDIT = "AUDIT";

    @Mock
    private UserRepository userRepository;

    private PermissionService permissionService;

    @BeforeEach
    void setUp() {
        permissionService = new PermissionService(
                List.of(provider(USERS_NAMESPACE, USERS, REPORTS), provider(REPORTS_NAMESPACE, REPORTS),
                        provider(AUDIT_NAMESPACE, AUDIT)),
                userRepository);
    }

    @Nested
    class GetAvailablePermissions {

        @Test
        void getAvailablePermissions_shouldReturnSortedDistinctPermissionsOfAllProviders() {
            assertThat(permissionService.getAvailablePermissions()).containsExactly(AUDIT, REPORTS, USERS);
        }

        @Test
        void getAvailablePermissions_shouldReturnUnmodifiableSet() {
            Set<String> available = permissionService.getAvailablePermissions();

            assertThatThrownBy(() -> available.add("OTHER")).isInstanceOf(UnsupportedOperationException.class);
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

            assertThat(permissionService.getEffectivePermissions(IDENTITY_ID)).containsExactly(AUDIT, REPORTS, USERS);
        }

        @Test
        void getEffectivePermissions_shouldReturnOnlyTheProviderPermissions_whenUserHasTheSystemRoleOfAProvider() {
            when(userRepository.findActiveRolePermissionsByIdentityId(IDENTITY_ID))
                    .thenReturn(List.of(system(USERS_NAMESPACE)));

            assertThat(permissionService.getEffectivePermissions(IDENTITY_ID)).containsExactly(REPORTS, USERS);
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

    private static PermissionProvider provider(String namespace, String... permissions) {
        PermissionProvider provider = mock(PermissionProvider.class, withSettings().strictness(Strictness.LENIENT));
        when(provider.getNamespace()).thenReturn(namespace);
        when(provider.getPermissions()).thenReturn(List.of(permissions));
        return provider;
    }
}
