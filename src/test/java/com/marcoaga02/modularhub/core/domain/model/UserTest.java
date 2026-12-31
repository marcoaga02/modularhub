package com.marcoaga02.modularhub.core.domain.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.OffsetDateTime;
import java.util.Set;

import static com.marcoaga02.modularhub.fixture.UserFixtures.adminRole;
import static com.marcoaga02.modularhub.fixture.UserFixtures.role;
import static com.marcoaga02.modularhub.fixture.UserFixtures.systemRole;
import static org.assertj.core.api.Assertions.assertThat;

class UserTest {

    @Test
    void isAdmin_shouldReturnTrue_whenOneOfTheRolesIsAdmin() {
        User user = new User();
        user.setRoles(Set.of(role("custom"), adminRole()));

        assertThat(user.isAdmin()).isTrue();
    }

    @Test
    void isAdmin_shouldReturnFalse_whenTheUserHasOnlyOtherRoles() {
        User user = new User();
        user.setRoles(Set.of(role("custom"), systemRole("USER_MANAGEMENT")));

        assertThat(user.isAdmin()).isFalse();
    }

    @Test
    void isActiveAdmin_shouldReturnTrue_whenTheAdminIsEnabledAndNotDeleted() {
        assertThat(enabledUser(adminRole()).isActiveAdmin()).isTrue();
    }

    @Test
    void isActiveAdmin_shouldReturnFalse_whenTheUserIsNotAdmin() {
        assertThat(enabledUser(role("custom")).isActiveAdmin()).isFalse();
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(booleans = false)
    void isActiveAdmin_shouldReturnFalse_whenTheAdminIsNotEnabled(Boolean enabled) {
        User user = enabledUser(adminRole());
        user.setEnabled(enabled);

        assertThat(user.isActiveAdmin()).isFalse();
    }

    @Test
    void isActiveAdmin_shouldReturnFalse_whenTheAdminIsDeleted() {
        User user = enabledUser(adminRole());
        user.setDeletedOn(OffsetDateTime.now());

        assertThat(user.isActiveAdmin()).isFalse();
    }

    private static User enabledUser(Role role) {
        User user = new User();
        user.setEnabled(true);
        user.setRoles(Set.of(role));
        return user;
    }
}
