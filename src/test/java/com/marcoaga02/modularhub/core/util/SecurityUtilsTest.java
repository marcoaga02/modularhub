package com.marcoaga02.modularhub.core.util;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class SecurityUtilsTest {

    private static final String PERMISSION = "SOME_PERMISSION";

    private static final String OTHER_PERMISSION = "OTHER_PERMISSION";

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void hasPermission_shouldReturnTrue_whenAuthenticationHasThePrefixedPermission() {
        authenticateWith(new SimpleGrantedAuthority("PERMISSION_" + PERMISSION));

        assertThat(SecurityUtils.hasPermission(PERMISSION)).isTrue();
    }

    @Test
    void hasPermission_shouldReturnFalse_whenAuthenticationHasAnotherPermission() {
        authenticateWith(new SimpleGrantedAuthority("PERMISSION_" + OTHER_PERMISSION));

        assertThat(SecurityUtils.hasPermission(PERMISSION)).isFalse();
    }

    @Test
    void hasPermission_shouldReturnFalse_whenAuthorityIsNotPrefixed() {
        authenticateWith(new SimpleGrantedAuthority(PERMISSION));

        assertThat(SecurityUtils.hasPermission(PERMISSION)).isFalse();
    }

    @Test
    void hasPermission_shouldReturnFalse_whenAuthorityValueIsNull() {
        GrantedAuthority nullAuthority = () -> null;
        authenticateWith(nullAuthority);

        assertThat(SecurityUtils.hasPermission(PERMISSION)).isFalse();
    }

    @Test
    void hasPermission_shouldReturnFalse_whenNoAuthentication() {
        SecurityContextHolder.getContext().setAuthentication(null);

        assertThat(SecurityUtils.hasPermission(PERMISSION)).isFalse();
    }

    @Test
    void hasAnyPermission_shouldReturnTrue_whenAuthenticationHasOneOfThePermissions() {
        authenticateWith(new SimpleGrantedAuthority("PERMISSION_" + PERMISSION));

        assertThat(SecurityUtils.hasAnyPermission(List.of(OTHER_PERMISSION, PERMISSION))).isTrue();
    }

    @Test
    void hasAnyPermission_shouldReturnFalse_whenAuthenticationHasNoneOfThePermissions() {
        authenticateWith(new SimpleGrantedAuthority("PERMISSION_THIRD_PERMISSION"));

        assertThat(SecurityUtils.hasAnyPermission(List.of(OTHER_PERMISSION, PERMISSION))).isFalse();
    }

    @Test
    void hasAnyPermission_shouldReturnFalse_whenAuthorityIsNotPrefixed() {
        authenticateWith(new SimpleGrantedAuthority(PERMISSION));

        assertThat(SecurityUtils.hasAnyPermission(List.of(OTHER_PERMISSION, PERMISSION))).isFalse();
    }

    @Test
    void hasAnyPermission_shouldReturnFalse_whenNoAuthentication() {
        SecurityContextHolder.getContext().setAuthentication(null);

        assertThat(SecurityUtils.hasAnyPermission(List.of(OTHER_PERMISSION, PERMISSION))).isFalse();
    }

    private static void authenticateWith(GrantedAuthority authority) {
        SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken("user", "password", List.of(authority)));
    }
}
