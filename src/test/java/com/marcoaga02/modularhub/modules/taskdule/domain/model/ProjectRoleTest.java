package com.marcoaga02.modularhub.modules.taskdule.domain.model;

import org.junit.jupiter.api.Test;

import static com.marcoaga02.modularhub.fixture.ProjectFixtures.projectAdminRole;
import static com.marcoaga02.modularhub.fixture.ProjectFixtures.projectRole;
import static com.marcoaga02.modularhub.fixture.ProjectFixtures.projectSystemRole;
import static org.assertj.core.api.Assertions.assertThat;

class ProjectRoleTest {

    @Test
    void getPermissions_shouldReturnEveryPermission_whenRoleIsAdmin() {
        assertThat(projectAdminRole().getPermissions()).containsExactlyInAnyOrder(ProjectPermission.values());
    }

    @Test
    void getPermissions_shouldReturnTheStoredPermissions_whenRoleIsNotAdmin() {
        assertThat(projectRole("editor", ProjectPermission.TASK_UPDATE).getPermissions())
                .containsExactly(ProjectPermission.TASK_UPDATE);
    }

    @Test
    void isAdmin_shouldBeTrueOnlyForTheAdminRole() {
        assertThat(projectAdminRole().isAdmin()).isTrue();
        assertThat(projectSystemRole().isAdmin()).isFalse();
        assertThat(projectRole("editor").isAdmin()).isFalse();
    }

    @Test
    void isSystem_shouldBeTrueForEveryRoleWithACode() {
        assertThat(projectAdminRole().isSystem()).isTrue();
        assertThat(projectSystemRole().isSystem()).isTrue();
        assertThat(projectRole("editor").isSystem()).isFalse();
    }
}
