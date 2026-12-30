package com.marcoaga02.modularhub.modules.taskdule.domain.repository;

import com.marcoaga02.modularhub.config.BaseRepositoryTest;
import com.marcoaga02.modularhub.core.domain.model.Language;
import com.marcoaga02.modularhub.core.domain.model.RoleTranslation;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.ProjectPermission;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.ProjectRole;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Set;

import static com.marcoaga02.modularhub.fixture.ProjectFixtures.projectAdminRole;
import static com.marcoaga02.modularhub.fixture.ProjectFixtures.projectRole;
import static org.assertj.core.api.Assertions.assertThat;

class ProjectRoleRepositoryTest extends BaseRepositoryTest {

    @Autowired
    private ProjectRoleRepository projectRoleRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void findByUuid_shouldReturnTheRoleWithItsTranslationsAndPermissions() {
        ProjectRole saved = projectRoleRepository.saveAndFlush(projectRole("editor", ProjectPermission.TASK_UPDATE));
        entityManager.clear();

        ProjectRole found = projectRoleRepository.findByUuid(saved.getUuid()).orElseThrow();

        assertThat(found.getPermissions()).containsExactly(ProjectPermission.TASK_UPDATE);
        assertThat(found.getTranslations()).isEqualTo(saved.getTranslations());
    }

    @Test
    void findByTranslatedName_shouldMatchTheNameIgnoringCaseOnlyInTheGivenLanguage() {
        ProjectRole role = projectRole("editor");
        role.setTranslations(Set.of(new RoleTranslation(Language.EN, "Editor", "Edits"),
                new RoleTranslation(Language.IT, "Redattore", "Modifica")));
        projectRoleRepository.save(role);

        assertThat(projectRoleRepository.findByTranslatedName(Language.IT, "REDATTORE")).contains(role);
        assertThat(projectRoleRepository.findByTranslatedName(Language.EN, "Redattore")).isEmpty();
    }

    @Test
    void existsByCode_shouldReturnWhetherTheSystemRoleExists() {
        projectRoleRepository.save(projectAdminRole());

        assertThat(projectRoleRepository.existsByCode("ADMIN")).isTrue();
        assertThat(projectRoleRepository.existsByCode("OTHER")).isFalse();
    }
}
