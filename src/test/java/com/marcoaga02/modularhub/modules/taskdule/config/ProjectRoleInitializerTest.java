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
    void run_shouldCreateTheAdminAndThenTheEditableMember_whenTheAdminDoesNotExist() {
        when(projectRoleRepository.existsByCode("ADMIN")).thenReturn(false);

        initializer.run(ARGS);

        verify(projectRoleRepository).saveAll(savedRoles.capture());
        assertThat(savedRoles.getValue()).extracting(ProjectRole::getCode).containsExactly("ADMIN", null);
        ProjectRole member = savedRoles.getValue().getLast();
        assertThat(member.getPermissions())
                .containsExactlyInAnyOrder(ProjectPermission.TASK_CREATE, ProjectPermission.TASK_UPDATE);
        assertThat(member.getTranslations())
                .extracting(RoleTranslation::getLanguage, RoleTranslation::getName)
                .containsExactlyInAnyOrder(tuple(Language.IT, "Membro"), tuple(Language.EN, "Member"));
    }

    @Test
    void run_shouldCreateNothing_whenTheAdminExists() {
        when(projectRoleRepository.existsByCode("ADMIN")).thenReturn(true);

        initializer.run(ARGS);

        verify(projectRoleRepository, never()).saveAll(any());
    }
}
