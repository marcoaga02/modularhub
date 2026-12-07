package com.marcoaga02.modularhub.modules.usermanagement.security;

import com.marcoaga02.modularhub.core.util.constant.CorePermissions;
import com.marcoaga02.modularhub.core.util.constant.SecurityConstants;
import com.marcoaga02.modularhub.modules.usermanagement.util.constant.UserManagementPermissions;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import static org.assertj.core.api.Assertions.assertThat;

class UserPermissionsTest {

    private final UserPermissions userPermissions = new UserPermissions();

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void canManageUsers_shouldReturnTrue_whenAuthenticationHasUserManagementPermission() {
        authenticateWith(SecurityConstants.PERMISSION_PREFIX + UserManagementPermissions.USER_MANAGEMENT);

        assertThat(userPermissions.canManageUsers()).isTrue();
    }

    @Test
    void canManageUsers_shouldReturnFalse_whenAuthenticationLacksUserManagementPermission() {
        authenticateWith(SecurityConstants.PERMISSION_PREFIX + CorePermissions.ROLE_MANAGEMENT);

        assertThat(userPermissions.canManageUsers()).isFalse();
    }

    private static void authenticateWith(String authority) {
        SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken("user", "password", authority));
    }

}
