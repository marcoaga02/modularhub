package com.marcoaga02.modularhub.modules.taskdule.api.mapper;

import com.marcoaga02.modularhub.modules.taskdule.api.dto.WorkflowResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.WorkflowStateResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.WorkflowTransitionDTO;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.WorkflowState;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;

import static com.marcoaga02.modularhub.fixture.WorkflowFixtures.state;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

class WorkflowMapperTest {

    private final WorkflowMapper mapper = new WorkflowMapperImpl();

    @Nested
    class ToStateDto {

        @Test
        void toStateDto_shouldExposeUuidAsIdAndCopyNameAndFlags() {
            WorkflowState state = state(null, "To Do", 0);
            state.setInitialState(true);

            assertThat(mapper.toStateDto(state))
                    .extracting(WorkflowStateResponseDTO::getId, WorkflowStateResponseDTO::getName,
                            WorkflowStateResponseDTO::getInitialState, WorkflowStateResponseDTO::getFinalState)
                    .containsExactly(state.getUuid(), "To Do", true, false);
        }

        @Test
        void toStateDto_shouldReturnNull_whenStateIsNull() {
            assertThat(mapper.toStateDto(null)).isNull();
        }
    }

    @Nested
    class ToTransitionDto {

        @Test
        void toTransitionDto_shouldExposeTheSourceUuidAsFromAndTheTargetUuidAsTo() {
            WorkflowState todo = state(null, "To Do", 0);
            WorkflowState done = state(null, "Done", 1);

            assertThat(mapper.toTransitionDto(todo, done))
                    .extracting(WorkflowTransitionDTO::getFrom, WorkflowTransitionDTO::getTo)
                    .containsExactly(todo.getUuid(), done.getUuid());
        }

        @Test
        void toTransitionDto_shouldReturnNull_whenSourceAndTargetAreNull() {
            assertThat(mapper.toTransitionDto(null, null)).isNull();
        }
    }

    @Nested
    class ToDto {

        @Test
        void toDto_shouldKeepTheOrderOfTheStates() {
            WorkflowState todo = state(null, "To Do", 0);
            WorkflowState done = state(null, "Done", 1);

            WorkflowResponseDTO dto = mapper.toDto(List.of(done, todo));

            assertThat(dto.getStates()).extracting(WorkflowStateResponseDTO::getName).containsExactly("Done", "To Do");
        }

        @Test
        void toDto_shouldListTheTransitionsOfEveryStateByTheTargetPosition() {
            WorkflowState todo = state(null, "To Do", 0);
            WorkflowState progress = state(null, "In Progress", 1);
            WorkflowState done = state(null, "Done", 2);
            todo.getTargets().addAll(List.of(done, progress));
            progress.getTargets().add(todo);

            WorkflowResponseDTO dto = mapper.toDto(List.of(todo, progress, done));

            assertThat(dto.getTransitions())
                    .extracting(WorkflowTransitionDTO::getFrom, WorkflowTransitionDTO::getTo)
                    .containsExactly(
                            tuple(todo.getUuid(), progress.getUuid()),
                            tuple(todo.getUuid(), done.getUuid()),
                            tuple(progress.getUuid(), todo.getUuid()));
        }

        @Test
        void toDto_shouldReturnNoStatesAndNoTransitions_whenTheListIsEmpty() {
            WorkflowResponseDTO dto = mapper.toDto(List.of());

            assertThat(dto.getStates()).isEmpty();
            assertThat(dto.getTransitions()).isEmpty();
        }
    }
}
