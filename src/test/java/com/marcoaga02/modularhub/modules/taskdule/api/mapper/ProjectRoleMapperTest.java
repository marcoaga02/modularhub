package com.marcoaga02.modularhub.modules.taskdule.api.mapper;

import com.marcoaga02.modularhub.core.api.dto.LanguageDTO;
import com.marcoaga02.modularhub.core.api.dto.RoleTranslationDTO;
import com.marcoaga02.modularhub.core.domain.model.Language;
import com.marcoaga02.modularhub.core.domain.model.RoleTranslation;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.ProjectPermissionDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.ProjectRoleRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.ProjectRoleResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.ProjectRoleSummaryDTO;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.ProjectPermission;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.ProjectRole;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static com.marcoaga02.modularhub.fixture.ProjectFixtures.projectAdminRole;
import static com.marcoaga02.modularhub.fixture.ProjectFixtures.projectRole;
import static com.marcoaga02.modularhub.fixture.ProjectFixtures.projectSystemRole;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

class ProjectRoleMapperTest {

    private final ProjectRoleMapper mapper = new ProjectRoleMapperImpl();

    @Nested
    class ToSummary {

        @Test
        void toSummary_shouldExposeUuidAsIdAndMarkTheAdminAsAdminAndSystem() {
            ProjectRole admin = projectAdminRole();

            assertThat(mapper.toSummary(admin))
                    .extracting(ProjectRoleSummaryDTO::getId, ProjectRoleSummaryDTO::getAdmin,
                            ProjectRoleSummaryDTO::getSystem)
                    .containsExactly(admin.getUuid(), true, true);
        }

        @Test
        void toSummary_shouldNotMarkTheOtherSystemRolesAsAdmin() {
            assertThat(mapper.toSummary(projectSystemRole()))
                    .extracting(ProjectRoleSummaryDTO::getAdmin, ProjectRoleSummaryDTO::getSystem)
                    .containsExactly(false, true);
        }

        @Test
        void toSummary_shouldMapTheTranslations() {
            ProjectRole role = projectRole("editor");
            role.setTranslations(Set.of(new RoleTranslation(Language.IT, "Redattore", "Modifica")));

            assertThat(mapper.toSummary(role).getTranslations())
                    .extracting(RoleTranslationDTO::getLanguage, RoleTranslationDTO::getName,
                            RoleTranslationDTO::getDescription)
                    .containsExactly(tuple(LanguageDTO.IT, "Redattore", "Modifica"));
        }

        @Test
        void toSummary_shouldReturnNull_whenRoleIsNull() {
            assertThat(mapper.toSummary(null)).isNull();
        }
    }

    @Nested
    class ToResponse {

        @Test
        void toResponse_shouldExposeTheRoleWithItsPermissionsAndTheMemberCount() {
            ProjectRole role = projectRole("editor", ProjectPermission.TASK_UPDATE);

            assertThat(mapper.toResponse(role, 3L))
                    .extracting(ProjectRoleResponseDTO::getId, ProjectRoleResponseDTO::getAdmin,
                            ProjectRoleResponseDTO::getSystem, ProjectRoleResponseDTO::getPermissions,
                            ProjectRoleResponseDTO::getMemberCount)
                    .containsExactly(role.getUuid(), false, false, Set.of(ProjectPermissionDTO.TASK_UPDATE), 3L);
        }

        @Test
        void toResponse_shouldExposeEveryPermission_whenRoleIsAdmin() {
            assertThat(mapper.toResponse(projectAdminRole(), 0L).getPermissions())
                    .containsExactlyInAnyOrder(ProjectPermissionDTO.values());
        }

        @Test
        void toResponse_shouldNotMarkTheOtherSystemRolesAsAdmin() {
            assertThat(mapper.toResponse(projectSystemRole(), 0L))
                    .extracting(ProjectRoleResponseDTO::getAdmin, ProjectRoleResponseDTO::getSystem)
                    .containsExactly(false, true);
        }
    }

    @Nested
    class UpdateEntity {

        @Test
        void updateEntity_shouldReplaceTranslationsAndPermissions() {
            ProjectRole role = projectRole("editor", ProjectPermission.TASK_UPDATE);
            ProjectRoleRequestDTO request = new ProjectRoleRequestDTO()
                    .translations(List.of(
                            new RoleTranslationDTO().language(LanguageDTO.EN).name("Lead").description("Leads")))
                    .permissions(Set.of(ProjectPermissionDTO.TASK_DELETE));

            assertThat(mapper.updateEntity(request, role)).isSameAs(role);

            assertThat(role.getTranslations()).containsExactly(new RoleTranslation(Language.EN, "Lead", "Leads"));
            assertThat(role.getPermissions()).containsExactly(ProjectPermission.TASK_DELETE);
        }

        @Test
        void updateEntity_shouldLeaveTheRoleUnchanged_whenRequestIsNull() {
            ProjectRole role = projectRole("editor", ProjectPermission.TASK_UPDATE);

            assertThat(mapper.updateEntity(null, role)).isSameAs(role);
            assertThat(role.getPermissions()).containsExactly(ProjectPermission.TASK_UPDATE);
        }
    }
}
