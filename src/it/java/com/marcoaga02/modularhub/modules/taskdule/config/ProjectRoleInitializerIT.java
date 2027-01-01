package com.marcoaga02.modularhub.modules.taskdule.config;

import com.marcoaga02.modularhub.config.BaseITWithMockIdentity;
import com.marcoaga02.modularhub.core.domain.model.Language;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.ProjectRole;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.ProjectRoleRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

@Transactional
class ProjectRoleInitializerIT extends BaseITWithMockIdentity {

    @Autowired
    private ProjectRoleInitializer projectRoleInitializer;

    @Autowired
    private ProjectRoleRepository projectRoleRepository;

    @Test
    void run_shouldHaveCreatedTheDefaultRolesOnlyOnce_whenStartedAgain() {
        projectRoleInitializer.run(new DefaultApplicationArguments());

        assertThat(projectRoleRepository.findAll())
                .extracting(ProjectRole::isAdmin)
                .containsExactlyInAnyOrder(true, false, false, false);
    }

    @Test
    void run_shouldNotCreateTheMemberAgain_whenItWasDeleted() {
        projectRoleRepository.delete(projectRoleRepository.findByTranslatedName(Language.EN, "Member").orElseThrow());

        projectRoleInitializer.run(new DefaultApplicationArguments());

        assertThat(projectRoleRepository.findByTranslatedName(Language.EN, "Member")).isEmpty();
    }
}
