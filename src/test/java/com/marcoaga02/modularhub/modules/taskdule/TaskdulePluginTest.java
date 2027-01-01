package com.marcoaga02.modularhub.modules.taskdule;

import com.marcoaga02.modularhub.core.SampleRole;
import com.marcoaga02.modularhub.core.domain.model.Language;
import com.marcoaga02.modularhub.modules.taskdule.util.constant.TaskdulePermissions;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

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
    void getName_shouldReturnTheI18nKey() {
        assertThat(plugin.getName()).isEqualTo("modules.taskdule.name");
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
                TaskdulePermissions.PROJECT_JOIN_ALL,
                TaskdulePermissions.PROJECT_ROLE_MANAGE,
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
    void getSampleRoles_shouldDeclareTheTaskduleSampleRoles() {
        assertThat(plugin.getSampleRoles())
                .extracting(role -> role.texts().get(Language.EN).name(), SampleRole::permissions)
                .containsExactly(
                        tuple("Project member", Set.of(TaskdulePermissions.PROJECT_READ)),
                        tuple("Project creator", Set.of(TaskdulePermissions.PROJECT_READ,
                                TaskdulePermissions.PROJECT_CREATE)),
                        tuple("Project configurator", Set.of(TaskdulePermissions.PROJECT_READ,
                                TaskdulePermissions.PROJECT_CREATE, TaskdulePermissions.PROJECT_ROLE_MANAGE,
                                TaskdulePermissions.DEFAULT_WORKFLOW_MANAGE)));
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
