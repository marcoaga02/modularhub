package com.marcoaga02.modularhub.core;

import com.marcoaga02.modularhub.core.util.constant.CorePermissions;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CorePermissionProviderTest {

    private final CorePermissionProvider provider = new CorePermissionProvider();

    @Test
    void getNamespace_shouldReturnTheCoreNamespace() {
        assertThat(provider.getNamespace()).isEqualTo("CORE");
    }

    @Test
    void getPermissions_shouldDeclareOnlyTheRoleManagementPermission() {
        assertThat(provider.getPermissions()).containsExactly(CorePermissions.ROLE_MANAGEMENT);
    }
}
