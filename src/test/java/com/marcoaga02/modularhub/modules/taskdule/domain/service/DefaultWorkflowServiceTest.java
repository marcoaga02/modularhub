package com.marcoaga02.modularhub.modules.taskdule.domain.service;

import com.marcoaga02.modularhub.core.api.dto.LanguageDTO;
import com.marcoaga02.modularhub.core.api.exception.ApplicationException;
import com.marcoaga02.modularhub.core.domain.model.Language;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.DefaultWorkflowResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.DefaultWorkflowStateRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.DefaultWorkflowStateResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.DefaultWorkflowStateTranslationDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.WorkflowStateOrderRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.WorkflowTransitionDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.WorkflowTransitionsRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.TaskduleExceptionCodes;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.workflow.InitialFinalStateException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.workflow.InitialStateException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.workflow.InvalidStateOrderException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.workflow.InvalidTransitionException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.workflow.InvalidWorkflowStateTranslationsException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.workflow.WorkflowStateAlreadyExistsException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.workflow.WorkflowStateNotFoundException;
import com.marcoaga02.modularhub.modules.taskdule.api.mapper.WorkflowMapper;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.DefaultWorkflowState;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.DefaultWorkflowStateTranslation;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.DefaultWorkflowStateRepository;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import static com.marcoaga02.modularhub.fixture.WorkflowFixtures.defaultState;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DefaultWorkflowServiceTest {

    private static final String UNKNOWN_UUID = "unknown-uuid";
    private static final DefaultWorkflowResponseDTO RESPONSE = new DefaultWorkflowResponseDTO();
    private static final DefaultWorkflowStateResponseDTO STATE_RESPONSE = new DefaultWorkflowStateResponseDTO();

    @Mock
    private DefaultWorkflowStateRepository defaultWorkflowStateRepository;

    @Mock
    private WorkflowMapper workflowMapper;

    @InjectMocks
    private DefaultWorkflowService defaultWorkflowService;

    private DefaultWorkflowState todo;

    private DefaultWorkflowState progress;

    private DefaultWorkflowState done;

    @BeforeEach
    void setUp() {
        todo = defaultState(0, "To Do", "Da fare");
        todo.setInitialState(true);
        progress = defaultState(1, "In Progress", "In corso");
        done = defaultState(2, "Done", "Completato");
        done.setFinalState(true);
        todo.getTargets().add(progress);
        progress.getTargets().addAll(List.of(todo, done));
    }

    @Nested
    class GetDefaultWorkflow {

        @Test
        void getDefaultWorkflow_shouldMapTheDefaultStatesInOrder() {
            givenDefaultWorkflow();
            when(workflowMapper.toDefaultDto(List.of(todo, progress, done))).thenReturn(RESPONSE);

            assertThat(defaultWorkflowService.getDefaultWorkflow()).isSameAs(RESPONSE);
        }
    }

    @Nested
    class CreateState {

        @Test
        void createState_shouldAppendTheStateWithTheStrippedNamesAndFlagsAndReturnIt() {
            givenDefaultWorkflow();
            givenTranslationsAreMapped();
            when(defaultWorkflowStateRepository.save(any())).then(returnsFirstArg());
            when(workflowMapper.toDefaultStateDto(any())).thenReturn(STATE_RESPONSE);

            assertThat(defaultWorkflowService.createState(request(" Review ", " Revisione ", false, true)))
                    .isSameAs(STATE_RESPONSE);

            DefaultWorkflowState created = created();
            assertThat(created)
                    .extracting(DefaultWorkflowState::getPosition, DefaultWorkflowState::isInitialState,
                            DefaultWorkflowState::isFinalState)
                    .containsExactly(3, false, true);
            assertThat(created.getTranslations()).containsExactlyInAnyOrder(
                    new DefaultWorkflowStateTranslation(Language.EN, "Review"),
                    new DefaultWorkflowStateTranslation(Language.IT, "Revisione"));
            assertThat(created.getTargets()).isEmpty();
            verify(workflowMapper).toDefaultStateDto(created);
        }

        @Test
        void createState_shouldThrowWorkflowStateAlreadyExistsException_whenTheNameIsTakenInOneLanguage() {
            givenDefaultWorkflow();
            givenTranslationsAreMapped();

            assertError(() -> defaultWorkflowService.createState(request("Review", "in CORSO", false, false)),
                    WorkflowStateAlreadyExistsException.class,
                    TaskduleExceptionCodes.Model.WorkflowState.ALREADY_EXISTS,
                    Map.of("value", "in CORSO"));
            verifyNothingSaved();
        }

        @Test
        void createState_shouldThrowInvalidWorkflowStateTranslationsException_whenALanguageIsMissing() {
            givenDefaultWorkflow();
            givenTranslationsAreMapped();
            DefaultWorkflowStateRequestDTO request = request(false, false, translation(LanguageDTO.EN, "Review"));

            assertError(() -> defaultWorkflowService.createState(request),
                    InvalidWorkflowStateTranslationsException.class,
                    TaskduleExceptionCodes.Model.WorkflowState.TRANSLATIONS_MISSING, Map.of("languages", "it"));
            verifyNothingSaved();
        }

        @Test
        void createState_shouldThrowInvalidWorkflowStateTranslationsException_whenALanguageIsRepeated() {
            givenDefaultWorkflow();
            givenTranslationsAreMapped();
            DefaultWorkflowStateRequestDTO request = request(false, false, translation(LanguageDTO.EN, "Review"),
                    translation(LanguageDTO.IT, "Revisione"), translation(LanguageDTO.EN, "Check"));

            assertError(() -> defaultWorkflowService.createState(request),
                    InvalidWorkflowStateTranslationsException.class,
                    TaskduleExceptionCodes.Model.WorkflowState.TRANSLATIONS_DUPLICATED, Map.of("languages", "en"));
            verifyNothingSaved();
        }

        @Test
        void createState_shouldThrowInitialFinalStateException_whenTheStateIsBothInitialAndFinal() {
            givenDefaultWorkflow();
            givenTranslationsAreMapped();

            assertError(() -> defaultWorkflowService.createState(request("Review", "Revisione", true, true)),
                    InitialFinalStateException.class, TaskduleExceptionCodes.Model.WorkflowState.INITIAL_AND_FINAL);
            assertThat(todo.isInitialState()).isTrue();
            verifyNothingSaved();
        }
    }

    @Nested
    class UpdateState {

        @Test
        void updateState_shouldReplaceTheNamesAndSetTheFlagsAndReturnIt() {
            givenDefaultWorkflow();
            givenTranslationsAreMapped();
            when(workflowMapper.toDefaultStateDto(progress)).thenReturn(STATE_RESPONSE);

            assertThat(defaultWorkflowService.updateState(progress.getUuid(),
                    request("Review", "Revisione", true, false))).isSameAs(STATE_RESPONSE);

            assertThat(progress.getTranslations()).containsExactlyInAnyOrder(
                    new DefaultWorkflowStateTranslation(Language.EN, "Review"),
                    new DefaultWorkflowStateTranslation(Language.IT, "Revisione"));
            assertThat(List.of(todo, progress, done)).filteredOn(DefaultWorkflowState::isInitialState)
                    .containsExactly(progress);
        }

        @Test
        void updateState_shouldAllowChangingOnlyTheCaseOfItsOwnNames() {
            givenDefaultWorkflow();
            givenTranslationsAreMapped();

            defaultWorkflowService.updateState(todo.getUuid(), request("TO DO", "DA FARE", true, false));

            assertThat(todo.getName(Language.IT)).isEqualTo("DA FARE");
        }

        @Test
        void updateState_shouldThrowWorkflowStateAlreadyExistsException_whenTheNameBelongsToAnotherState() {
            givenDefaultWorkflow();
            givenTranslationsAreMapped();

            assertError(() -> defaultWorkflowService.updateState(progress.getUuid(),
                            request("DONE", "In corso", false, false)),
                    WorkflowStateAlreadyExistsException.class,
                    TaskduleExceptionCodes.Model.WorkflowState.ALREADY_EXISTS,
                    Map.of("value", "DONE"));
            assertThat(progress.getName(Language.EN)).isEqualTo("In Progress");
        }

        @Test
        void updateState_shouldThrowInitialStateException_whenTheInitialFlagIsRemovedFromTheInitialState() {
            givenDefaultWorkflow();
            givenTranslationsAreMapped();

            assertError(() -> defaultWorkflowService.updateState(todo.getUuid(),
                            request("To Do", "Da fare", false, false)),
                    InitialStateException.class, TaskduleExceptionCodes.Model.WorkflowState.INITIAL_REQUIRED);
            assertThat(todo.isInitialState()).isTrue();
        }

        @Test
        void updateState_shouldThrowWorkflowStateNotFoundException_whenTheStateIsNotInTheDefaultWorkflow() {
            givenDefaultWorkflow();

            assertError(() -> defaultWorkflowService.updateState(UNKNOWN_UUID, request("Review", "Revisione", false,
                            false)),
                    WorkflowStateNotFoundException.class, TaskduleExceptionCodes.Model.WorkflowState.NOT_FOUND);
        }
    }

    @Nested
    class DeleteState {

        @Test
        void deleteState_shouldDeleteTheStateWithItsTransitions() {
            givenDefaultWorkflow();

            defaultWorkflowService.deleteState(progress.getUuid());

            verify(defaultWorkflowStateRepository).delete(progress);
            assertThat(todo.getTargets()).isEmpty();
        }

        @Test
        void deleteState_shouldThrowInitialStateException_whenTheStateIsInitial() {
            givenDefaultWorkflow();

            assertError(() -> defaultWorkflowService.deleteState(todo.getUuid()),
                    InitialStateException.class, TaskduleExceptionCodes.Model.WorkflowState.INITIAL_NOT_DELETABLE);
            verify(defaultWorkflowStateRepository, never()).delete(any());
        }

        @Test
        void deleteState_shouldThrowWorkflowStateNotFoundException_whenTheStateIsNotInTheDefaultWorkflow() {
            givenDefaultWorkflow();

            assertError(() -> defaultWorkflowService.deleteState(UNKNOWN_UUID),
                    WorkflowStateNotFoundException.class, TaskduleExceptionCodes.Model.WorkflowState.NOT_FOUND);
            verify(defaultWorkflowStateRepository, never()).delete(any());
        }
    }

    @Nested
    class ReorderStates {

        @Test
        void reorderStates_shouldSetThePositionsInTheGivenOrder() {
            givenDefaultWorkflow();

            defaultWorkflowService.reorderStates(order(done, todo, progress));

            assertThat(List.of(done, todo, progress)).extracting(DefaultWorkflowState::getPosition)
                    .containsExactly(0, 1, 2);
        }

        @Test
        void reorderStates_shouldThrowInvalidStateOrderException_whenAStateIsMissing() {
            givenDefaultWorkflow();
            WorkflowStateOrderRequestDTO request = order(done, todo);

            assertError(() -> defaultWorkflowService.reorderStates(request),
                    InvalidStateOrderException.class, TaskduleExceptionCodes.Model.WorkflowState.INVALID_ORDER);
            assertThat(List.of(todo, progress, done)).extracting(DefaultWorkflowState::getPosition)
                    .containsExactly(0, 1, 2);
        }
    }

    @Nested
    class UpdateTransitions {

        @Test
        void updateTransitions_shouldReplaceAllTheTransitions() {
            givenDefaultWorkflow();

            defaultWorkflowService.updateTransitions(transitions(transition(todo, done), transition(done, todo)));

            assertThat(todo.getTargets()).containsExactly(done);
            assertThat(progress.getTargets()).isEmpty();
            assertThat(done.getTargets()).containsExactly(todo);
        }

        @Test
        void updateTransitions_shouldThrowInvalidTransitionException_whenATransitionPointsToItsOwnState() {
            givenDefaultWorkflow();
            WorkflowTransitionsRequestDTO request = transitions(transition(todo, done), transition(done, done));

            assertError(() -> defaultWorkflowService.updateTransitions(request),
                    InvalidTransitionException.class, TaskduleExceptionCodes.Model.WorkflowTransition.SELF_LOOP);
            assertThat(todo.getTargets()).containsExactly(progress);
        }
    }

    private void givenDefaultWorkflow() {
        when(defaultWorkflowStateRepository.findAllByOrderByPosition()).thenReturn(List.of(todo, progress, done));
    }

    private void givenTranslationsAreMapped() {
        when(workflowMapper.toTranslation(any())).then(invocation -> {
            DefaultWorkflowStateTranslationDTO dto = invocation.getArgument(0);
            return new DefaultWorkflowStateTranslation(Language.valueOf(dto.getLanguage().name()), dto.getName());
        });
    }

    private DefaultWorkflowState created() {
        ArgumentCaptor<DefaultWorkflowState> created = ArgumentCaptor.forClass(DefaultWorkflowState.class);
        verify(defaultWorkflowStateRepository).save(created.capture());
        return created.getValue();
    }

    private void verifyNothingSaved() {
        verify(defaultWorkflowStateRepository, never()).save(any());
        verify(workflowMapper, never()).toDefaultStateDto(any());
    }

    private static void assertError(ThrowingCallable call, Class<? extends ApplicationException> type,
                                    String errorCode) {
        assertError(call, type, errorCode, Map.of());
    }

    private static void assertError(ThrowingCallable call, Class<? extends ApplicationException> type,
                                    String errorCode, Map<String, Object> params) {
        assertThatThrownBy(call).isInstanceOfSatisfying(type, ex -> {
            assertThat(ex.getErrorCode()).isEqualTo(errorCode);
            assertThat(ex.getParams()).isEqualTo(params);
        });
    }

    private static DefaultWorkflowStateRequestDTO request(String englishName, String italianName,
                                                          boolean initialState, boolean finalState) {
        return request(initialState, finalState, translation(LanguageDTO.EN, englishName),
                translation(LanguageDTO.IT, italianName));
    }

    private static DefaultWorkflowStateRequestDTO request(boolean initialState, boolean finalState,
                                                          DefaultWorkflowStateTranslationDTO... translations) {
        return new DefaultWorkflowStateRequestDTO()
                .translations(List.of(translations))
                .initialState(initialState)
                .finalState(finalState);
    }

    private static DefaultWorkflowStateTranslationDTO translation(LanguageDTO language, String name) {
        return new DefaultWorkflowStateTranslationDTO().language(language).name(name);
    }

    private static WorkflowStateOrderRequestDTO order(DefaultWorkflowState... states) {
        return new WorkflowStateOrderRequestDTO()
                .stateIds(Stream.of(states).map(DefaultWorkflowState::getUuid).toList());
    }

    private static WorkflowTransitionDTO transition(DefaultWorkflowState from, DefaultWorkflowState to) {
        return new WorkflowTransitionDTO().from(from.getUuid()).to(to.getUuid());
    }

    private static WorkflowTransitionsRequestDTO transitions(WorkflowTransitionDTO... transitions) {
        return new WorkflowTransitionsRequestDTO().transitions(Set.of(transitions));
    }
}
