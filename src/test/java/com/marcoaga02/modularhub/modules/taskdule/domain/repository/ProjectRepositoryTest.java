package com.marcoaga02.modularhub.modules.taskdule.domain.repository;

import com.marcoaga02.modularhub.config.BaseRepositoryTest;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.Project;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.OffsetDateTime;

import static com.marcoaga02.modularhub.fixture.ProjectFixtures.project;
import static org.assertj.core.api.Assertions.assertThat;

class ProjectRepositoryTest extends BaseRepositoryTest {

    @Autowired
    private ProjectRepository projectRepository;

    @Autowired
    private EntityManager entityManager;

    @Nested
    class FindByUuidAndDeletedOnIsNull {

        @Test
        void findByUuidAndDeletedOnIsNull_shouldReturnTheProject_whenItIsNotDeleted() {
            Project project = save(project("ALPHA"), null);

            assertThat(projectRepository.findByUuidAndDeletedOnIsNull(project.getUuid()))
                    .hasValueSatisfying(found -> assertThat(found.getCode()).isEqualTo("ALPHA"));
        }

        @Test
        void findByUuidAndDeletedOnIsNull_shouldReturnEmpty_whenTheProjectIsDeleted() {
            Project project = save(project("ALPHA"), OffsetDateTime.now());

            assertThat(projectRepository.findByUuidAndDeletedOnIsNull(project.getUuid())).isEmpty();
        }
    }

    @Nested
    class FindWithLockByUuidAndDeletedOnIsNull {

        @Test
        void findWithLockByUuidAndDeletedOnIsNull_shouldReturnTheProject_whenItIsNotDeleted() {
            Project project = save(project("ALPHA"), null);

            assertThat(projectRepository.findWithLockByUuidAndDeletedOnIsNull(project.getUuid()))
                    .hasValueSatisfying(found -> assertThat(found.getCode()).isEqualTo("ALPHA"));
        }

        @Test
        void findWithLockByUuidAndDeletedOnIsNull_shouldReturnEmpty_whenTheProjectIsDeleted() {
            Project project = save(project("ALPHA"), OffsetDateTime.now());

            assertThat(projectRepository.findWithLockByUuidAndDeletedOnIsNull(project.getUuid())).isEmpty();
        }
    }

    @Nested
    class ExistsByCode {

        @Test
        void existsByCode_shouldReturnTrue_whenTheCodeBelongsToADeletedProject() {
            save(project("ALPHA"), OffsetDateTime.now());

            assertThat(projectRepository.existsByCode("ALPHA")).isTrue();
        }

        @Test
        void existsByCode_shouldReturnFalse_whenNoProjectHasTheCode() {
            save(project("ALPHA"), null);

            assertThat(projectRepository.existsByCode("BETA")).isFalse();
        }
    }

    @Nested
    class ExistsByNameIgnoreCaseAndDeletedOnIsNull {

        @Test
        void existsByNameIgnoreCaseAndDeletedOnIsNull_shouldReturnTrue_whenAnActiveProjectHasTheNameInAnotherCase() {
            save(project("ALPHA"), null);

            assertThat(projectRepository.existsByNameIgnoreCaseAndDeletedOnIsNull("NAME-alpha")).isTrue();
        }

        @Test
        void existsByNameIgnoreCaseAndDeletedOnIsNull_shouldReturnFalse_whenOnlyADeletedProjectHasTheName() {
            save(project("ALPHA"), OffsetDateTime.now());

            assertThat(projectRepository.existsByNameIgnoreCaseAndDeletedOnIsNull("name-ALPHA")).isFalse();
        }
    }

    @Nested
    class ExistsByNameIgnoreCaseAndDeletedOnIsNullAndUuidNot {

        @Test
        void existsByNameIgnoreCaseAndDeletedOnIsNullAndUuidNot_shouldReturnFalse_whenOnlyTheExcludedProjectHasTheName() {
            Project project = save(project("ALPHA"), null);

            assertThat(projectRepository.existsByNameIgnoreCaseAndDeletedOnIsNullAndUuidNot("NAME-ALPHA", project.getUuid()))
                    .isFalse();
        }

        @Test
        void existsByNameIgnoreCaseAndDeletedOnIsNullAndUuidNot_shouldReturnTrue_whenAnotherActiveProjectHasTheName() {
            save(project("ALPHA"), null);
            Project other = save(project("BETA"), null);

            assertThat(projectRepository.existsByNameIgnoreCaseAndDeletedOnIsNullAndUuidNot("name-alpha", other.getUuid()))
                    .isTrue();
        }

        @Test
        void existsByNameIgnoreCaseAndDeletedOnIsNullAndUuidNot_shouldReturnFalse_whenTheOtherProjectIsDeleted() {
            save(project("ALPHA"), OffsetDateTime.now());
            Project other = save(project("BETA"), null);

            assertThat(projectRepository.existsByNameIgnoreCaseAndDeletedOnIsNullAndUuidNot("name-ALPHA", other.getUuid()))
                    .isFalse();
        }
    }

    private Project save(Project project, OffsetDateTime deletedOn) {
        project.setDeletedOn(deletedOn);
        projectRepository.save(project);

        entityManager.flush();
        entityManager.clear();

        return project;
    }
}
