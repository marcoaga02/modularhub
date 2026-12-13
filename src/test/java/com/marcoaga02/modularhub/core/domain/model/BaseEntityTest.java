package com.marcoaga02.modularhub.core.domain.model;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class BaseEntityTest {

    private static final String UUID = "3f1c2a7e-0000-4000-8000-000000000001";
    private static final String OTHER_UUID = "3f1c2a7e-0000-4000-8000-000000000002";

    @Test
    void equals_shouldReturnTrue_whenSameClassAndUuid() {
        User user = user(UUID);
        User sameUser = user(UUID);

        assertThat(user).isEqualTo(sameUser).hasSameHashCodeAs(sameUser);
    }

    @Test
    void equals_shouldReturnFalse_whenUuidDiffers() {
        assertThat(user(UUID)).isNotEqualTo(user(OTHER_UUID));
    }

    @Test
    void equals_shouldReturnFalse_whenEntityClassDiffers() {
        assertThat(user(UUID)).isNotEqualTo(role(UUID));
    }

    @Test
    void equals_shouldReturnFalse_whenOtherIsNotAnEntity() {
        assertThat(user(UUID)).isNotEqualTo(UUID);
    }

    @Test
    void equals_shouldReturnFalse_whenOtherIsNull() {
        assertThat(user(UUID).equals(null)).isFalse();
    }

    private static User user(String uuid) {
        User user = new User();
        user.setUuid(uuid);
        return user;
    }

    private static Role role(String uuid) {
        Role role = new Role();
        role.setUuid(uuid);
        return role;
    }
}
