package com.marcoaga02.modularhub.modules.taskdule.api.mapper;

import com.marcoaga02.modularhub.core.api.dto.LanguageDTO;
import com.marcoaga02.modularhub.core.domain.model.Language;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.DefaultWorkflowResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.DefaultWorkflowStateResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.DefaultWorkflowStateTranslationDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.WorkflowResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.WorkflowStateResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.WorkflowTransitionDTO;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.DefaultWorkflowState;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.DefaultWorkflowStateTranslation;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.WorkflowState;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static com.marcoaga02.modularhub.fixture.WorkflowFixtures.defaultState;
import static com.marcoaga02.modularhub.fixture.WorkflowFixtures.state;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

class WorkflowMapperTest {

    private final WorkflowMapper mapper = new WorkflowMapperImpl();

    @Nested
    class ToStateDto {

        @Test
        void toStateDto_shouldExposeUuidAsIdAndCopyNameFlagsAndTaskCount() {
            WorkflowState state = state(null, "To Do", 0);
            state.setInitialState(true);

            assertThat(mapper.toStateDto(state, 4L))
                    .extracting(WorkflowStateResponseDTO::getId, WorkflowStateResponseDTO::getName,
                            WorkflowStateResponseDTO::getInitialState, WorkflowStateResponseDTO::getFinalState,
                            WorkflowStateResponseDTO::getTaskCount)
                    .containsExactly(state.getUuid(), "To Do", true, false, 4L);
        }

        @Test
        void toStateDto_shouldReturnNull_whenStateIsNull() {
            assertThat(mapper.toStateDto(null, 0L)).isNull();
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

            WorkflowResponseDTO dto = mapper.toDto(List.of(done, todo), Map.of());

            assertThat(dto.getStates()).extracting(WorkflowStateResponseDTO::getName).containsExactly("Done", "To Do");
        }

        @Test
        void toDto_shouldSetTheTaskCountOfEveryStateAndZeroForTheStatesWithoutTasks() {
            WorkflowState todo = state(null, "To Do", 0);
            WorkflowState done = state(null, "Done", 1);

            WorkflowResponseDTO dto = mapper.toDto(List.of(todo, done), Map.of(todo.getUuid(), 5L));

            assertThat(dto.getStates()).extracting(WorkflowStateResponseDTO::getTaskCount).containsExactly(5L, 0L);
        }

        @Test
        void toDto_shouldListTheTransitionsOfEveryStateByTheTargetPosition() {
            WorkflowState todo = state(null, "To Do", 0);
            WorkflowState progress = state(null, "In Progress", 1);
            WorkflowState done = state(null, "Done", 2);
            todo.getTargets().addAll(List.of(done, progress));
            progress.getTargets().add(todo);

            WorkflowResponseDTO dto = mapper.toDto(List.of(todo, progress, done), Map.of());

            assertThat(dto.getTransitions())
                    .extracting(WorkflowTransitionDTO::getFrom, WorkflowTransitionDTO::getTo)
                    .containsExactly(
                            tuple(todo.getUuid(), progress.getUuid()),
                            tuple(todo.getUuid(), done.getUuid()),
                            tuple(progress.getUuid(), todo.getUuid()));
        }

        @Test
        void toDto_shouldReturnNoStatesAndNoTransitions_whenTheListIsEmpty() {
            WorkflowResponseDTO dto = mapper.toDto(List.of(), Map.of());

            assertThat(dto.getStates()).isEmpty();
            assertThat(dto.getTransitions()).isEmpty();
        }
    }

    @Nested
    class ToDefaultStateDto {

        @Test
        void toDefaultStateDto_shouldExposeUuidAsIdAndCopyTranslationsAndFlags() {
            DefaultWorkflowState state = defaultState(0, "To Do", "Da fare");
            state.setFinalState(true);

            DefaultWorkflowStateResponseDTO dto = mapper.toDefaultStateDto(state);

            assertThat(dto)
                    .extracting(DefaultWorkflowStateResponseDTO::getId,
                            DefaultWorkflowStateResponseDTO::getInitialState,
                            DefaultWorkflowStateResponseDTO::getFinalState)
                    .containsExactly(state.getUuid(), false, true);
            assertThat(dto.getTranslations())
                    .extracting(DefaultWorkflowStateTranslationDTO::getLanguage,
                            DefaultWorkflowStateTranslationDTO::getName)
                    .containsExactlyInAnyOrder(tuple(LanguageDTO.EN, "To Do"), tuple(LanguageDTO.IT, "Da fare"));
        }

        @Test
        void toDefaultStateDto_shouldReturnNull_whenStateIsNull() {
            assertThat(mapper.toDefaultStateDto(null)).isNull();
        }
    }

    @Nested
    class ToTranslation {

        @Test
        void toTranslation_shouldConvertTheLanguageAndCopyTheName() {
            assertThat(mapper.toTranslation(new DefaultWorkflowStateTranslationDTO().language(LanguageDTO.IT)
                    .name("Da fare")))
                    .isEqualTo(new DefaultWorkflowStateTranslation(Language.IT, "Da fare"));
        }

        @Test
        void toTranslation_shouldReturnNull_whenTranslationIsNull() {
            assertThat(mapper.toTranslation(null)).isNull();
        }
    }

    @Nested
    class ToDefaultDto {

        @Test
        void toDefaultDto_shouldKeepTheOrderOfTheStatesAndListTheirTransitionsByTheTargetPosition() {
            DefaultWorkflowState todo = defaultState(0, "To Do", "Da fare");
            DefaultWorkflowState progress = defaultState(1, "In Progress", "In corso");
            DefaultWorkflowState done = defaultState(2, "Done", "Completato");
            todo.getTargets().addAll(List.of(done, progress));

            DefaultWorkflowResponseDTO dto = mapper.toDefaultDto(List.of(done, todo, progress));

            assertThat(dto.getStates())
                    .extracting(DefaultWorkflowStateResponseDTO::getId)
                    .containsExactly(done.getUuid(), todo.getUuid(), progress.getUuid());
            assertThat(dto.getTransitions())
                    .extracting(WorkflowTransitionDTO::getFrom, WorkflowTransitionDTO::getTo)
                    .containsExactly(
                            tuple(todo.getUuid(), progress.getUuid()),
                            tuple(todo.getUuid(), done.getUuid()));
        }
    }
}
