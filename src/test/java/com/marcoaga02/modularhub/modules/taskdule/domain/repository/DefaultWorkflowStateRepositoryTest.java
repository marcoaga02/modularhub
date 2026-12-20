package com.marcoaga02.modularhub.modules.taskdule.domain.repository;

import com.marcoaga02.modularhub.config.BaseRepositoryTest;
import com.marcoaga02.modularhub.core.domain.model.Language;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.DefaultWorkflowState;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;

import static com.marcoaga02.modularhub.fixture.WorkflowFixtures.defaultState;
import static org.assertj.core.api.Assertions.assertThat;

class DefaultWorkflowStateRepositoryTest extends BaseRepositoryTest {

    @Autowired
    private DefaultWorkflowStateRepository defaultWorkflowStateRepository;

    @Autowired
    private EntityManager entityManager;

    @Nested
    class FindAllByOrderByPosition {

        @Test
        void findAllByOrderByPosition_shouldReturnTheStatesOrderedByPosition() {
            defaultWorkflowStateRepository.saveAll(List.of(
                    defaultState(2, "Done", "Completato"), defaultState(0, "To Do", "Da fare"),
                    defaultState(1, "Doing", "In corso")));
            flushAndClear();

            assertThat(defaultWorkflowStateRepository.findAllByOrderByPosition())
                    .extracting(state -> state.getName(Language.EN))
                    .containsExactly("To Do", "Doing", "Done");
        }

        @Test
        void findAllByOrderByPosition_shouldLoadTheTargetsAndTheTranslationsOfTheStates() {
            DefaultWorkflowState todo = defaultState(0, "To Do", "Da fare");
            DefaultWorkflowState done = defaultState(1, "Done", "Completato");
            todo.getTargets().add(done);
            defaultWorkflowStateRepository.saveAll(List.of(todo, done));
            flushAndClear();

            List<DefaultWorkflowState> states = defaultWorkflowStateRepository.findAllByOrderByPosition();
            entityManager.clear();

            assertThat(states.getFirst().getTargets())
                    .extracting(state -> state.getName(Language.EN))
                    .containsExactly("Done");
            assertThat(states.getLast().getTargets()).isEmpty();
        }
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }
}
