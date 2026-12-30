package com.marcoaga02.modularhub.modules.taskdule.api.mapper;

import com.marcoaga02.modularhub.modules.taskdule.api.dto.JoinableProjectResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.ProjectCreateRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.ProjectPermissionDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.ProjectResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.ProjectUpdateRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.Project;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.ProjectPermission;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.ProjectRole;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static com.marcoaga02.modularhub.fixture.ProjectFixtures.project;
import static com.marcoaga02.modularhub.fixture.ProjectFixtures.projectAdminRole;
import static com.marcoaga02.modularhub.fixture.ProjectFixtures.projectRole;
import static org.assertj.core.api.Assertions.assertThat;

class ProjectMapperTest {

    private final ProjectMapper mapper = new ProjectMapperImpl(new ProjectRoleMapperImpl());

    @Nested
    class ToDto {

        @Test
        void toDto_shouldExposeUuidAsId() {
            Project project = new Project();

            assertThat(mapper.toDto(project, projectRole("member")).getId()).isEqualTo(project.getUuid());
        }

        @Test
        void toDto_shouldCopyNameDescriptionAndCodeOfTheProject() {
            assertThat(mapper.toDto(project("ALPHA"), projectAdminRole()))
                    .extracting(ProjectResponseDTO::getName, ProjectResponseDTO::getDescription,
                            ProjectResponseDTO::getCode)
                    .containsExactly("name-ALPHA", "description-ALPHA", "ALPHA");
        }

        @Test
        void toDto_shouldExposeTheRoleWithItsPermissions() {
            ProjectRole role = projectRole("editor", ProjectPermission.TASK_UPDATE);

            ProjectResponseDTO dto = mapper.toDto(project("ALPHA"), role);

            assertThat(dto.getRole().getId()).isEqualTo(role.getUuid());
            assertThat(dto.getPermissions()).containsExactly(ProjectPermissionDTO.TASK_UPDATE);
        }

        @Test
        void toDto_shouldExposeEveryPermission_whenRoleIsAdmin() {
            assertThat(mapper.toDto(project("ALPHA"), projectAdminRole()).getPermissions())
                    .containsExactlyInAnyOrder(ProjectPermissionDTO.values());
        }

        @Test
        void toDto_shouldReturnNull_whenProjectAndRoleAreNull() {
            assertThat(mapper.toDto(null, null)).isNull();
        }
    }

    @Nested
    class ToJoinableDto {

        @Test
        void toJoinableDto_shouldExposeUuidNameAndCode() {
            Project project = project("ALPHA");

            assertThat(mapper.toJoinableDto(project))
                    .extracting(JoinableProjectResponseDTO::getId, JoinableProjectResponseDTO::getName,
                            JoinableProjectResponseDTO::getCode)
                    .containsExactly(project.getUuid(), "name-ALPHA", "ALPHA");
        }

        @Test
        void toJoinableDto_shouldReturnNull_whenProjectIsNull() {
            assertThat(mapper.toJoinableDto(null)).isNull();
        }
    }

    @Nested
    class UpdateEntityFromCreateRequest {

        @Test
        void updateEntity_shouldCopyNameDescriptionAndCode_whenCreateRequestIsGiven() {
            Project project = new Project();

            Project result = mapper.updateEntity(
                    new ProjectCreateRequestDTO().name("Alpha").description("First").code("ALPHA"), project);

            assertThat(result).isSameAs(project);
            assertThat(project)
                    .extracting(Project::getName, Project::getDescription, Project::getCode)
                    .containsExactly("Alpha", "First", "ALPHA");
        }

        @Test
        void updateEntity_shouldLeaveProjectUnchanged_whenCreateRequestIsNull() {
            Project project = project("ALPHA");

            Project result = mapper.updateEntity((ProjectCreateRequestDTO) null, project);

            assertThat(result).isSameAs(project);
            assertThat(project.getName()).isEqualTo("name-ALPHA");
        }
    }

    @Nested
    class UpdateEntityFromUpdateRequest {

        @Test
        void updateEntity_shouldCopyNameAndDescriptionAndKeepTheCode_whenUpdateRequestIsGiven() {
            Project project = project("ALPHA");

            Project result = mapper.updateEntity(new ProjectUpdateRequestDTO().name("Beta").description("Second"), project);

            assertThat(result).isSameAs(project);
            assertThat(project)
                    .extracting(Project::getName, Project::getDescription, Project::getCode)
                    .containsExactly("Beta", "Second", "ALPHA");
        }

        @Test
        void updateEntity_shouldLeaveProjectUnchanged_whenUpdateRequestIsNull() {
            Project project = project("ALPHA");

            Project result = mapper.updateEntity((ProjectUpdateRequestDTO) null, project);

            assertThat(result).isSameAs(project);
            assertThat(project.getName()).isEqualTo("name-ALPHA");
        }
    }
}
