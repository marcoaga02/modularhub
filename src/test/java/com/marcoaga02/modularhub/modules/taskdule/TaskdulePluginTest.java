package com.marcoaga02.modularhub.modules.taskdule;

import com.marcoaga02.modularhub.core.domain.model.Language;
import com.marcoaga02.modularhub.modules.taskdule.util.constant.TaskdulePermissions;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TaskdulePluginTest {

    private final TaskdulePlugin plugin = new TaskdulePlugin();

    @Test
    void getNamespace_shouldReturnTheModuleNamespace() {
        assertThat(plugin.getNamespace()).isEqualTo("TASKDULE");
    }

    @Test
    void getPath_shouldReturnTheFrontendRoutePath() {
        assertThat(plugin.getPath()).isEqualTo("taskdule");
    }

    @Test
    void getName_shouldReturnTheModuleName() {
        assertThat(plugin.getName()).isEqualTo("taskdule");
    }

    @Test
    void getDescription_shouldReturnTheI18nKey() {
        assertThat(plugin.getDescription()).isEqualTo("modules.taskdule.description");
    }

    @Test
    void getIcon_shouldReturnThePrimeIconsClass() {
        assertThat(plugin.getIcon()).isEqualTo("pi pi-objects-column");
    }

    @Test
    void getPermissions_shouldDeclareTheTaskdulePermissionsInDisplayOrder() {
        assertThat(plugin.getPermissions()).containsExactly(
                TaskdulePermissions.PROJECT_READ,
                TaskdulePermissions.PROJECT_CREATE,
                TaskdulePermissions.PROJECT_UPDATE,
                TaskdulePermissions.PROJECT_DELETE,
                TaskdulePermissions.PROJECT_WORKFLOW_MANAGE,
                TaskdulePermissions.DEFAULT_WORKFLOW_MANAGE);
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
    void getSampleRoles_shouldDeclareNoSampleRole() {
        assertThat(plugin.getSampleRoles()).isEmpty();
    }
}
