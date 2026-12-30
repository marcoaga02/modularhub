package com.marcoaga02.modularhub.modules.taskdule.domain.model;

import org.junit.jupiter.api.Test;

import static com.marcoaga02.modularhub.fixture.ProjectFixtures.projectAdminRole;
import static com.marcoaga02.modularhub.fixture.ProjectFixtures.projectRole;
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
}
