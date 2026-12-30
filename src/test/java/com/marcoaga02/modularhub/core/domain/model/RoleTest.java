package com.marcoaga02.modularhub.core.domain.model;

import com.marcoaga02.modularhub.core.util.constant.CorePermissions;
import com.marcoaga02.modularhub.core.util.constant.SecurityConstants;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class RoleTest {

    @Test
    void isAdmin_shouldBeTrueOnlyForTheAdminRole() {
        assertThat(roleWithCode(SecurityConstants.ADMIN_ROLE_CODE).isAdmin()).isTrue();
        assertThat(roleWithCode(CorePermissions.NAMESPACE).isAdmin()).isFalse();
        assertThat(roleWithCode(null).isAdmin()).isFalse();
    }

    @Test
    void isSystem_shouldBeTrueForEveryRoleWithACode() {
        assertThat(roleWithCode(SecurityConstants.ADMIN_ROLE_CODE).isSystem()).isTrue();
        assertThat(roleWithCode(CorePermissions.NAMESPACE).isSystem()).isTrue();
        assertThat(roleWithCode(null).isSystem()).isFalse();
    }

    private static Role roleWithCode(String code) {
        Role role = new Role();
        role.setCode(code);
        return role;
    }
}
