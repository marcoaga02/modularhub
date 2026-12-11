package com.marcoaga02.modularhub.modules.usermanagement;

import com.marcoaga02.modularhub.core.SampleRole;
import com.marcoaga02.modularhub.core.domain.model.Language;
import com.marcoaga02.modularhub.core.util.constant.CorePermissions;
import com.marcoaga02.modularhub.modules.usermanagement.util.constant.UserManagementPermissions;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

class UserManagementPluginTest {

    private final UserManagementPlugin plugin = new UserManagementPlugin();

    @Test
    void getNamespace_shouldReturnTheModuleNamespace() {
        assertThat(plugin.getNamespace()).isEqualTo("USER_MANAGEMENT");
    }

    @Test
    void getPath_shouldReturnTheFrontendRoutePath() {
        assertThat(plugin.getPath()).isEqualTo("user-management");
    }

    @Test
    void getName_shouldReturnTheModuleName() {
        assertThat(plugin.getName()).isEqualTo("user-management");
    }

    @Test
    void getDescription_shouldReturnTheI18nKey() {
        assertThat(plugin.getDescription()).isEqualTo("modules.user-management.description");
    }

    @Test
    void getIcon_shouldReturnThePrimeIconsClass() {
        assertThat(plugin.getIcon()).isEqualTo("pi pi-user");
    }

    @Test
    void getPermissions_shouldDeclareTheUserManagementPermissionsInDisplayOrder() {
        assertThat(plugin.getPermissions()).containsExactly(
                UserManagementPermissions.USER_READ,
                UserManagementPermissions.USER_CREATE,
                UserManagementPermissions.USER_UPDATE,
                UserManagementPermissions.USER_DELETE,
                UserManagementPermissions.USER_ROLE_ASSIGNMENT,
                UserManagementPermissions.USER_PASSWORD_RESET);
    }

    @Test
    void getSystemRoleTexts_shouldDeclareANonBlankNameAndDescriptionForEveryLanguage() {
        assertThat(plugin.getSystemRoleTexts())
                .containsOnlyKeys(Language.values())
                .allSatisfy((language, text) -> {
                    assertThat(text.name()).isNotBlank();
                    assertThat(text.description()).isNotBlank();
                });
    }

    @Test
    void getSampleRoles_shouldDeclareTheUserManagementSampleRoles() {
        assertThat(plugin.getSampleRoles())
                .extracting(role -> role.texts().get(Language.EN).name(), SampleRole::permissions)
                .containsExactly(
                        tuple("User viewer", Set.of(UserManagementPermissions.USER_READ)),
                        tuple("User editor", Set.of(UserManagementPermissions.USER_UPDATE,
                                UserManagementPermissions.USER_PASSWORD_RESET)),
                        tuple("User access manager", Set.of(UserManagementPermissions.USER_CREATE,
                                UserManagementPermissions.USER_UPDATE, UserManagementPermissions.USER_ROLE_ASSIGNMENT,
                                CorePermissions.ROLE_MANAGEMENT)));
    }

    @Test
    void getSampleRoles_shouldDeclareANonBlankNameAndDescriptionForEveryLanguage() {
        assertThat(plugin.getSampleRoles())
                .allSatisfy(role -> assertThat(role.texts())
                        .containsOnlyKeys(Language.values())
                        .allSatisfy((language, text) -> {
                            assertThat(text.name()).isNotBlank();
                            assertThat(text.description()).isNotBlank();
                        }));
    }
}
