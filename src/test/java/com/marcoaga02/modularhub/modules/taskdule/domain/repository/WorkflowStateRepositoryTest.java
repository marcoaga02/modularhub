package com.marcoaga02.modularhub.modules.taskdule.domain.repository;

import com.marcoaga02.modularhub.config.BaseRepositoryTest;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.Project;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.WorkflowState;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;

import static com.marcoaga02.modularhub.fixture.ProjectFixtures.project;
import static com.marcoaga02.modularhub.fixture.WorkflowFixtures.state;
import static org.assertj.core.api.Assertions.assertThat;

class WorkflowStateRepositoryTest extends BaseRepositoryTest {

    @Autowired
    private WorkflowStateRepository workflowStateRepository;

    @Autowired
    private ProjectRepository projectRepository;

    @Autowired
    private EntityManager entityManager;

    @Nested
    class FindByProjectOrderByPosition {

        @Test
        void findByProjectOrderByPosition_shouldReturnOnlyTheStatesOfTheProjectOrderedByPosition() {
            Project alpha = projectRepository.save(project("ALPHA"));
            Project beta = projectRepository.save(project("BETA"));
            workflowStateRepository.saveAll(List.of(
                    state(alpha, "Done", 2), state(alpha, "To Do", 0), state(beta, "Other", 1), state(alpha, "Doing", 1)));
            flushAndClear();

            assertThat(workflowStateRepository.findByProjectOrderByPosition(alpha))
                    .extracting(WorkflowState::getName)
                    .containsExactly("To Do", "Doing", "Done");
        }

        @Test
        void findByProjectOrderByPosition_shouldLoadTheTargetsOfTheStates() {
            Project alpha = projectRepository.save(project("ALPHA"));
            WorkflowState todo = state(alpha, "To Do", 0);
            WorkflowState done = state(alpha, "Done", 1);
            todo.getTargets().add(done);
            workflowStateRepository.saveAll(List.of(todo, done));
            flushAndClear();

            List<WorkflowState> states = workflowStateRepository.findByProjectOrderByPosition(alpha);
            entityManager.clear();

            assertThat(states.getFirst().getTargets()).extracting(WorkflowState::getName).containsExactly("Done");
            assertThat(states.getLast().getTargets()).isEmpty();
        }
    }

    @Nested
    class FindByProjectAndInitialStateTrue {

        @Test
        void findByProjectAndInitialStateTrue_shouldReturnTheInitialStateOfTheProject() {
            Project alpha = projectRepository.save(project("ALPHA"));
            Project beta = projectRepository.save(project("BETA"));
            WorkflowState alphaInitial = state(alpha, "Backlog", 1);
            alphaInitial.setInitialState(true);
            WorkflowState betaInitial = state(beta, "To Do", 0);
            betaInitial.setInitialState(true);
            workflowStateRepository.saveAll(List.of(state(alpha, "To Do", 0), alphaInitial, betaInitial));
            flushAndClear();

            assertThat(workflowStateRepository.findByProjectAndInitialStateTrue(alpha))
                    .hasValueSatisfying(found -> assertThat(found.getName()).isEqualTo("Backlog"));
        }
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }
}
