package com.marcoaga02.modularhub.modules.taskdule.api.mapper;

import com.marcoaga02.modularhub.modules.taskdule.api.dto.ProjectCreateRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.ProjectResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.ProjectRoleDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.ProjectUpdateRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.Project;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.ProjectRole;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static com.marcoaga02.modularhub.fixture.ProjectFixtures.project;
import static org.assertj.core.api.Assertions.assertThat;

class ProjectMapperTest {

    private final ProjectMapper mapper = new ProjectMapperImpl();

    @Nested
    class ToDto {

        @Test
        void toDto_shouldExposeUuidAsId() {
            Project project = new Project();

            assertThat(mapper.toDto(project, ProjectRole.MEMBER).getId()).isEqualTo(project.getUuid());
        }

        @Test
        void toDto_shouldCopyNameDescriptionCodeAndRole() {
            ProjectResponseDTO dto = mapper.toDto(project("ALPHA"), ProjectRole.ADMIN);

            assertThat(dto)
                    .extracting(ProjectResponseDTO::getName, ProjectResponseDTO::getDescription,
                            ProjectResponseDTO::getCode, ProjectResponseDTO::getRole)
                    .containsExactly("name-ALPHA", "description-ALPHA", "ALPHA", ProjectRoleDTO.ADMIN);
        }

        @Test
        void toDto_shouldReturnNull_whenProjectAndRoleAreNull() {
            assertThat(mapper.toDto(null, null)).isNull();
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
