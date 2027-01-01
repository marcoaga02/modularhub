package com.marcoaga02.modularhub.modules.taskdule.config;

import com.marcoaga02.modularhub.core.RoleText;
import com.marcoaga02.modularhub.core.domain.model.Language;
import com.marcoaga02.modularhub.core.domain.model.RoleTranslation;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.ProjectPermission;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.ProjectRole;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.ProjectRoleRepository;
import com.marcoaga02.modularhub.modules.taskdule.util.constant.ProjectRoleConstants;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Slf4j
@Component
public class ProjectRoleInitializer implements ApplicationRunner {

    private final ProjectRoleRepository projectRoleRepository;

    public ProjectRoleInitializer(ProjectRoleRepository projectRoleRepository) {
        this.projectRoleRepository = projectRoleRepository;
    }

    @Override
    @Transactional
    public void run(@NonNull ApplicationArguments args) {
        if (projectRoleRepository.existsByCode(ProjectRoleConstants.ADMIN_CODE)) {
            return;
        }

        projectRoleRepository.saveAll(List.of(
                admin(),
                editable(ProjectRoleConstants.COORDINATOR_TEXTS, ProjectRoleConstants.COORDINATOR_PERMISSIONS),
                editable(ProjectRoleConstants.MEMBER_TEXTS, ProjectRoleConstants.MEMBER_PERMISSIONS),
                editable(ProjectRoleConstants.OBSERVER_TEXTS, ProjectRoleConstants.OBSERVER_PERMISSIONS)));
        log.info("Project roles initialized");
    }

    private static ProjectRole admin() {
        ProjectRole role = new ProjectRole();
        role.setCode(ProjectRoleConstants.ADMIN_CODE);
        role.setTranslations(RoleTranslation.fromTexts(ProjectRoleConstants.ADMIN_TEXTS));
        return role;
    }

    private static ProjectRole editable(Map<Language, RoleText> texts, Set<ProjectPermission> permissions) {
        ProjectRole role = new ProjectRole();
        role.setTranslations(RoleTranslation.fromTexts(texts));
        role.setPermissions(new HashSet<>(permissions));
        return role;
    }
}
