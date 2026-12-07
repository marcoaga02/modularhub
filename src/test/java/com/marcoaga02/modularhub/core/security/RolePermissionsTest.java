package com.marcoaga02.modularhub.core.security;

import com.marcoaga02.modularhub.core.util.constant.CorePermissions;
import com.marcoaga02.modularhub.core.util.constant.SecurityConstants;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import static org.assertj.core.api.Assertions.assertThat;

class RolePermissionsTest {

    private final RolePermissions rolePermissions = new RolePermissions();

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void canManageRoles_shouldReturnTrue_whenAuthenticationHasRoleManagementPermission() {
        authenticateWith(SecurityConstants.PERMISSION_PREFIX + CorePermissions.ROLE_MANAGEMENT);

        assertThat(rolePermissions.canManageRoles()).isTrue();
    }

    @Test
    void canManageRoles_shouldReturnFalse_whenAuthenticationLacksRoleManagementPermission() {
        authenticateWith(SecurityConstants.PERMISSION_PREFIX + "OTHER_PERMISSION");

        assertThat(rolePermissions.canManageRoles()).isFalse();
    }

    private static void authenticateWith(String authority) {
        SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken("user", "password", authority));
    }
}
