package com.marcoaga02.modularhub.modules.taskdule.config;

import com.marcoaga02.modularhub.core.domain.model.RoleTranslation;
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

        projectRoleRepository.saveAll(List.of(admin(), member()));
        log.info("Project roles initialized");
    }

    private static ProjectRole admin() {
        ProjectRole role = new ProjectRole();
        role.setCode(ProjectRoleConstants.ADMIN_CODE);
        role.setTranslations(RoleTranslation.fromTexts(ProjectRoleConstants.ADMIN_TEXTS));
        return role;
    }

    private static ProjectRole member() {
        ProjectRole role = new ProjectRole();
        role.setTranslations(RoleTranslation.fromTexts(ProjectRoleConstants.MEMBER_TEXTS));
        role.setPermissions(new HashSet<>(ProjectRoleConstants.MEMBER_PERMISSIONS));
        return role;
    }
}
