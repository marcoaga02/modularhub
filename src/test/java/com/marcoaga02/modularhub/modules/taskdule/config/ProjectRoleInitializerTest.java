package com.marcoaga02.modularhub.modules.taskdule.config;

import com.marcoaga02.modularhub.core.domain.model.Language;
import com.marcoaga02.modularhub.core.domain.model.RoleTranslation;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.ProjectPermission;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.ProjectRole;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.ProjectRoleRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.DefaultApplicationArguments;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProjectRoleInitializerTest {

    private static final DefaultApplicationArguments ARGS = new DefaultApplicationArguments();

    @Mock
    private ProjectRoleRepository projectRoleRepository;

    @InjectMocks
    private ProjectRoleInitializer initializer;

    @Captor
    private ArgumentCaptor<List<ProjectRole>> savedRoles;

    @Test
    void run_shouldCreateTheAdminAndThenTheEditableRoles_whenTheAdminDoesNotExist() {
        when(projectRoleRepository.existsByCode("ADMIN")).thenReturn(false);

        initializer.run(ARGS);

        verify(projectRoleRepository).saveAll(savedRoles.capture());
        assertThat(savedRoles.getValue()).extracting(ProjectRole::getCode).containsExactly("ADMIN", null, null, null);
        assertThat(savedRoles.getValue())
                .extracting(role -> nameOf(role, Language.IT), role -> nameOf(role, Language.EN))
                .containsExactly(
                        tuple("Amministratore", "Administrator"),
                        tuple("Coordinatore", "Coordinator"),
                        tuple("Membro", "Member"),
                        tuple("Osservatore", "Observer"));
        assertThat(savedRoles.getValue().subList(1, 4))
                .extracting(ProjectRole::getPermissions)
                .containsExactly(
                        Set.of(ProjectPermission.TASK_READ, ProjectPermission.TASK_CREATE,
                                ProjectPermission.TASK_UPDATE, ProjectPermission.TASK_DELETE,
                                ProjectPermission.MEMBER_MANAGE, ProjectPermission.WORKFLOW_MANAGE),
                        Set.of(ProjectPermission.TASK_READ, ProjectPermission.TASK_CREATE,
                                ProjectPermission.TASK_UPDATE),
                        Set.of(ProjectPermission.TASK_READ));
    }

    @Test
    void run_shouldCreateNothing_whenTheAdminExists() {
        when(projectRoleRepository.existsByCode("ADMIN")).thenReturn(true);

        initializer.run(ARGS);

        verify(projectRoleRepository, never()).saveAll(any());
    }

    private static String nameOf(ProjectRole role, Language language) {
        return role.getTranslations().stream()
                .filter(translation -> translation.getLanguage() == language)
                .map(RoleTranslation::getName)
                .findFirst()
                .orElseThrow();
    }
}
