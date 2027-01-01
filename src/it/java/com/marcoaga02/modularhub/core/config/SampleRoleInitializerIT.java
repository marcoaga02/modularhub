package com.marcoaga02.modularhub.core.config;

import com.marcoaga02.modularhub.config.BaseITWithMockIdentity;
import com.marcoaga02.modularhub.core.domain.model.Language;
import com.marcoaga02.modularhub.core.domain.model.Role;
import com.marcoaga02.modularhub.core.domain.model.RoleTranslation;
import com.marcoaga02.modularhub.core.domain.repository.RoleRepository;
import com.marcoaga02.modularhub.modules.taskdule.util.constant.TaskdulePermissions;
import com.marcoaga02.modularhub.modules.usermanagement.util.constant.UserManagementPermissions;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.test.context.TestPropertySource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

@TestPropertySource(properties = "modularhub.sample-roles.enabled=true")
class SampleRoleInitializerIT extends BaseITWithMockIdentity {

    @Autowired
    private SampleRoleInitializer sampleRoleInitializer;

    @Autowired
    private RoleRepository roleRepository;

    @AfterEach
    void cleanUp() {
        roleRepository.deleteAll(customRoles());
    }

    @Test
    void run_shouldCreateTheSampleRolesOnlyOnce_whenStartedAgain() {
        sampleRoleInitializer.run(new DefaultApplicationArguments());

        assertThat(customRoles())
                .extracting(SampleRoleInitializerIT::englishName, Role::getNamespace)
                .containsExactlyInAnyOrder(
                        tuple("User viewer", UserManagementPermissions.NAMESPACE),
                        tuple("User editor", UserManagementPermissions.NAMESPACE),
                        tuple("User access manager", UserManagementPermissions.NAMESPACE),
                        tuple("Project member", TaskdulePermissions.NAMESPACE),
                        tuple("Project creator", TaskdulePermissions.NAMESPACE),
                        tuple("Project configurator", TaskdulePermissions.NAMESPACE));
    }

    private List<Role> customRoles() {
        return roleRepository.findAll().stream()
                .filter(role -> !role.isSystem())
                .toList();
    }

    private static String englishName(Role role) {
        return role.getTranslations().stream()
                .filter(translation -> translation.getLanguage() == Language.EN)
                .map(RoleTranslation::getName)
                .findFirst()
                .orElseThrow();
    }
}
