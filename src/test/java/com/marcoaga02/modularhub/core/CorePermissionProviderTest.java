package com.marcoaga02.modularhub.core;

import com.marcoaga02.modularhub.core.domain.model.Language;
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
    void getIcon_shouldReturnTheCogIcon() {
        assertThat(provider.getIcon()).isEqualTo("pi pi-server");
    }

    @Test
    void getPermissions_shouldDeclareOnlyTheRoleManagementPermission() {
        assertThat(provider.getPermissions()).containsExactly(CorePermissions.ROLE_MANAGEMENT);
    }

    @Test
    void getSystemRoleTexts_shouldDeclareANonBlankNameAndDescriptionForEveryLanguage() {
        assertThat(provider.getSystemRoleTexts())
                .containsOnlyKeys(Language.values())
                .allSatisfy((language, text) -> {
                    assertThat(text.name()).isNotBlank();
                    assertThat(text.description()).isNotBlank();
                });
    }

    @Test
    void getSampleRoles_shouldDeclareNoSampleRoles() {
        assertThat(provider.getSampleRoles()).isEmpty();
    }
}
