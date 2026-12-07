package com.marcoaga02.modularhub.core.config;

import com.marcoaga02.modularhub.core.PermissionProvider;
import com.marcoaga02.modularhub.core.domain.model.Role;
import com.marcoaga02.modularhub.core.domain.repository.RoleRepository;
import com.marcoaga02.modularhub.core.util.constant.SecurityConstants;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.DefaultApplicationArguments;

import java.util.List;
import java.util.Optional;

import static com.marcoaga02.modularhub.fixture.UserFixtures.adminRole;
import static com.marcoaga02.modularhub.fixture.UserFixtures.systemRole;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SystemRoleInitializerTest {

    private static final DefaultApplicationArguments ARGS = new DefaultApplicationArguments();
    private static final String CORE = "CORE";
    private static final String USERS = "USER_MANAGEMENT";

    @Mock
    private RoleRepository roleRepository;

    private SystemRoleInitializer initializer;

    @BeforeEach
    void setUp() {
        initializer = new SystemRoleInitializer(roleRepository, List.of(provider(CORE), provider(USERS)));
    }

    @Test
    void run_shouldCreateTheAdminRoleAndOneSystemRolePerProvider_whenNoneExists() {
        when(roleRepository.findByCode(any())).thenReturn(Optional.empty());

        initializer.run(ARGS);

        ArgumentCaptor<Role> saved = ArgumentCaptor.forClass(Role.class);
        verify(roleRepository, times(3)).save(saved.capture());
        assertThat(saved.getAllValues())
                .extracting(Role::getCode, Role::getName, Role::isSystem)
                .containsExactly(
                        tuple(SecurityConstants.ADMIN_ROLE_CODE, "SYSTEM_ADMIN", true),
                        tuple(CORE, "SYSTEM_CORE", true),
                        tuple(USERS, "SYSTEM_USER_MANAGEMENT", true));
        assertThat(saved.getAllValues()).allSatisfy(role -> assertThat(role.getPermissions()).isEmpty());
    }

    @Test
    void run_shouldCreateOnlyTheMissingSystemRoles_whenSomeAlreadyExist() {
        when(roleRepository.findByCode(SecurityConstants.ADMIN_ROLE_CODE)).thenReturn(Optional.of(adminRole()));
        when(roleRepository.findByCode(CORE)).thenReturn(Optional.empty());
        when(roleRepository.findByCode(USERS)).thenReturn(Optional.of(systemRole(USERS)));

        initializer.run(ARGS);

        ArgumentCaptor<Role> saved = ArgumentCaptor.forClass(Role.class);
        verify(roleRepository).save(saved.capture());
        assertThat(saved.getValue().getCode()).isEqualTo(CORE);
    }

    @Test
    void run_shouldRenameExistingSystemRoles_whenTheirNameHasNoSystemPrefix() {
        Role admin = adminRole();
        admin.setName(SecurityConstants.ADMIN_ROLE_CODE);
        when(roleRepository.findByCode(SecurityConstants.ADMIN_ROLE_CODE)).thenReturn(Optional.of(admin));
        when(roleRepository.findByCode(CORE)).thenReturn(Optional.of(systemRole(CORE)));
        when(roleRepository.findByCode(USERS)).thenReturn(Optional.of(systemRole(USERS)));

        initializer.run(ARGS);

        assertThat(admin)
                .extracting(Role::getCode, Role::getName)
                .containsExactly(SecurityConstants.ADMIN_ROLE_CODE, "SYSTEM_ADMIN");
        verify(roleRepository).save(admin);
        verify(roleRepository, times(1)).save(any());
    }

    @Test
    void run_shouldNotSaveAnything_whenEverySystemRoleAlreadyExists() {
        when(roleRepository.findByCode(SecurityConstants.ADMIN_ROLE_CODE)).thenReturn(Optional.of(adminRole()));
        when(roleRepository.findByCode(CORE)).thenReturn(Optional.of(systemRole(CORE)));
        when(roleRepository.findByCode(USERS)).thenReturn(Optional.of(systemRole(USERS)));

        initializer.run(ARGS);

        verify(roleRepository, never()).save(any());
    }

    private static PermissionProvider provider(String namespace) {
        PermissionProvider provider = mock(PermissionProvider.class);
        when(provider.getNamespace()).thenReturn(namespace);
        return provider;
    }
}
