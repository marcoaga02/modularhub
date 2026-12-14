package com.marcoaga02.modularhub.modules.taskflow;

import com.marcoaga02.modularhub.core.domain.model.Language;
import com.marcoaga02.modularhub.modules.taskflow.util.constant.TaskFlowPermissions;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TaskFlowPluginTest {

    private final TaskFlowPlugin plugin = new TaskFlowPlugin();

    @Test
    void getNamespace_shouldReturnTheModuleNamespace() {
        assertThat(plugin.getNamespace()).isEqualTo("TASKFLOW");
    }

    @Test
    void getPath_shouldReturnTheFrontendRoutePath() {
        assertThat(plugin.getPath()).isEqualTo("taskflow");
    }

    @Test
    void getName_shouldReturnTheModuleName() {
        assertThat(plugin.getName()).isEqualTo("taskflow");
    }

    @Test
    void getDescription_shouldReturnTheI18nKey() {
        assertThat(plugin.getDescription()).isEqualTo("modules.taskflow.description");
    }

    @Test
    void getIcon_shouldReturnThePrimeIconsClass() {
        assertThat(plugin.getIcon()).isEqualTo("pi pi-objects-column");
    }

    @Test
    void getPermissions_shouldDeclareTheTaskFlowPermissionsInDisplayOrder() {
        assertThat(plugin.getPermissions()).containsExactly(
                TaskFlowPermissions.PROJECT_READ,
                TaskFlowPermissions.PROJECT_CREATE,
                TaskFlowPermissions.PROJECT_UPDATE,
                TaskFlowPermissions.PROJECT_DELETE);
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
