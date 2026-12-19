package com.marcoaga02.modularhub.modules.taskdule.domain.service;

import com.marcoaga02.modularhub.core.api.exception.ApplicationException;
import com.marcoaga02.modularhub.core.domain.model.Language;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.WorkflowResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.WorkflowStateOrderRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.WorkflowStateRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.WorkflowStateResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.WorkflowTransitionDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.WorkflowTransitionsRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.TaskduleExceptionCodes;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.project.ProjectNotFoundException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.workflow.FinalStateException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.workflow.InitialFinalStateException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.workflow.InitialStateException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.workflow.InvalidStateOrderException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.workflow.InvalidTransitionException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.workflow.WorkflowStateAlreadyExistsException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.workflow.WorkflowStateNotFoundException;
import com.marcoaga02.modularhub.modules.taskdule.api.mapper.WorkflowMapper;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.DefaultWorkflowState;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.Project;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.WorkflowState;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.DefaultWorkflowStateRepository;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.ProjectRepository;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.WorkflowStateRepository;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

import static com.marcoaga02.modularhub.fixture.ProjectFixtures.project;
import static com.marcoaga02.modularhub.fixture.WorkflowFixtures.defaultState;
import static com.marcoaga02.modularhub.fixture.WorkflowFixtures.state;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WorkflowServiceTest {

    private static final String PROJECT_UUID = "project-uuid";
    private static final String UNKNOWN_UUID = "unknown-uuid";
    private static final WorkflowResponseDTO RESPONSE = new WorkflowResponseDTO();
    private static final WorkflowStateResponseDTO STATE_RESPONSE = new WorkflowStateResponseDTO();

    @Mock
    private DefaultWorkflowStateRepository defaultWorkflowStateRepository;

    @Mock
    private WorkflowStateRepository workflowStateRepository;

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private WorkflowMapper workflowMapper;

    @InjectMocks
    private WorkflowService workflowService;

    @Captor
    private ArgumentCaptor<Collection<WorkflowState>> savedStates;

    private Project project;

    private WorkflowState todo;

    private WorkflowState progress;

    private WorkflowState done;

    @BeforeEach
    void setUp() {
        project = project("ALPHA");
        todo = state(project, "To Do", 0);
        todo.setInitialState(true);
        progress = state(project, "In Progress", 1);
        done = state(project, "Done", 2);
        done.setFinalState(true);
        todo.getTargets().add(progress);
        progress.getTargets().addAll(List.of(todo, done));
    }

    @Nested
    class CopyDefaultWorkflow {

        @Test
        void copyDefaultWorkflow_shouldSaveACopyOfEveryDefaultStateInTheGivenLanguageForTheProject() {
            DefaultWorkflowState defaultTodo = defaultState(0, "To Do", "Da fare");
            defaultTodo.setInitialState(true);
            DefaultWorkflowState defaultDone = defaultState(1, "Done", "Fatto");
            defaultDone.setFinalState(true);
            when(defaultWorkflowStateRepository.findAll()).thenReturn(List.of(defaultTodo, defaultDone));

            workflowService.copyDefaultWorkflow(project, Language.IT);

            verify(workflowStateRepository).saveAll(savedStates.capture());
            assertThat(savedStates.getValue())
                    .extracting(WorkflowState::getProject, WorkflowState::getName, WorkflowState::getPosition,
                            WorkflowState::isInitialState, WorkflowState::isFinalState)
                    .containsExactlyInAnyOrder(
                            tuple(project, "Da fare", 0, true, false),
                            tuple(project, "Fatto", 1, false, true));
        }

        @Test
        void copyDefaultWorkflow_shouldPointTheTransitionsOfTheCopiesToTheCopiedStates() {
            DefaultWorkflowState defaultTodo = defaultState(0, "To Do", "Da fare");
            DefaultWorkflowState defaultProgress = defaultState(1, "In Progress", "In corso");
            DefaultWorkflowState defaultDone = defaultState(2, "Done", "Fatto");
            defaultTodo.getTargets().addAll(List.of(defaultProgress, defaultDone));
            defaultProgress.getTargets().add(defaultDone);
            when(defaultWorkflowStateRepository.findAll())
                    .thenReturn(List.of(defaultTodo, defaultProgress, defaultDone));

            workflowService.copyDefaultWorkflow(project, Language.EN);

            verify(workflowStateRepository).saveAll(savedStates.capture());
            Collection<WorkflowState> copies = savedStates.getValue();
            assertThat(copyNamed(copies, "To Do").getTargets())
                    .containsExactlyInAnyOrder(copyNamed(copies, "In Progress"), copyNamed(copies, "Done"));
            assertThat(copyNamed(copies, "In Progress").getTargets()).containsExactly(copyNamed(copies, "Done"));
            assertThat(copyNamed(copies, "Done").getTargets()).isEmpty();
        }
    }

    @Nested
    class GetWorkflow {

        @Test
        void getWorkflow_shouldMapTheStatesOfTheProjectInOrder() {
            givenWorkflow(todo, progress, done);
            when(workflowMapper.toDto(List.of(todo, progress, done))).thenReturn(RESPONSE);

            assertThat(workflowService.getWorkflow(PROJECT_UUID)).isSameAs(RESPONSE);

            verify(workflowStateRepository).findByProjectOrderByPosition(project);
        }

        @Test
        void getWorkflow_shouldThrowProjectNotFoundException_whenProjectDoesNotExist() {
            when(projectRepository.findByUuidAndDeletedOnIsNull(PROJECT_UUID)).thenReturn(Optional.empty());

            assertError(() -> workflowService.getWorkflow(PROJECT_UUID), ProjectNotFoundException.class,
                    TaskduleExceptionCodes.Model.Project.NOT_FOUND);
            verifyNoInteractions(workflowStateRepository, workflowMapper);
        }
    }

    @Nested
    class CreateState {

        @Test
        void createState_shouldAppendTheStateWithTheStrippedNameAndFlagsAndReturnIt() {
            givenWorkflow(todo, progress, done);
            givenSaveReturnsTheState();
            when(workflowMapper.toStateDto(any())).thenReturn(STATE_RESPONSE);

            assertThat(workflowService.createState(PROJECT_UUID, request(" Review ", false, true)))
                    .isSameAs(STATE_RESPONSE);

            WorkflowState created = created();
            assertThat(created)
                    .extracting(WorkflowState::getProject, WorkflowState::getName, WorkflowState::getPosition,
                            WorkflowState::isInitialState, WorkflowState::isFinalState)
                    .containsExactly(project, "Review", 3, false, true);
            assertThat(created.getTargets()).isEmpty();
            verify(workflowMapper).toStateDto(created);
        }

        @Test
        void createState_shouldPlaceTheStateFirst_whenTheWorkflowHasNoStates() {
            givenWorkflow();
            givenSaveReturnsTheState();

            workflowService.createState(PROJECT_UUID, request("Review", false, false));

            assertThat(created().getPosition()).isZero();
        }

        @Test
        void createState_shouldMoveTheInitialFlag_whenTheNewStateIsInitial() {
            givenWorkflow(todo, progress, done);
            givenSaveReturnsTheState();

            workflowService.createState(PROJECT_UUID, request("Backlog", true, false));

            assertThat(created().isInitialState()).isTrue();
            assertThat(todo.isInitialState()).isFalse();
        }

        @Test
        void createState_shouldThrowWorkflowStateAlreadyExistsException_whenTheNameDiffersOnlyByCase() {
            givenWorkflow(todo, progress, done);

            assertError(() -> workflowService.createState(PROJECT_UUID, request(" to do ", false, false)),
                    WorkflowStateAlreadyExistsException.class, TaskduleExceptionCodes.Model.WorkflowState.ALREADY_EXISTS,
                    Map.of("value", "to do"));
            verifyNothingSaved();
        }

        @Test
        void createState_shouldThrowInitialFinalStateException_whenTheStateIsBothInitialAndFinal() {
            givenWorkflow(todo, progress, done);

            assertError(() -> workflowService.createState(PROJECT_UUID, request("Review", true, true)),
                    InitialFinalStateException.class, TaskduleExceptionCodes.Model.WorkflowState.INITIAL_AND_FINAL);
            verifyNothingSaved();
        }

        @Test
        void createState_shouldThrowProjectNotFoundException_whenProjectDoesNotExist() {
            when(projectRepository.findByUuidAndDeletedOnIsNull(PROJECT_UUID)).thenReturn(Optional.empty());

            assertError(() -> workflowService.createState(PROJECT_UUID, request("Review", false, false)),
                    ProjectNotFoundException.class, TaskduleExceptionCodes.Model.Project.NOT_FOUND);
            verifyNoInteractions(workflowStateRepository, workflowMapper);
        }
    }

    @Nested
    class UpdateState {

        @Test
        void updateState_shouldRenameTheStateAndSetItsFlagsAndReturnIt() {
            givenWorkflow(todo, progress, done);
            when(workflowMapper.toStateDto(progress)).thenReturn(STATE_RESPONSE);

            assertThat(workflowService.updateState(PROJECT_UUID, progress.getUuid(), request(" Review ", false, true)))
                    .isSameAs(STATE_RESPONSE);

            assertThat(progress)
                    .extracting(WorkflowState::getName, WorkflowState::isInitialState, WorkflowState::isFinalState)
                    .containsExactly("Review", false, true);
        }

        @Test
        void updateState_shouldAllowChangingOnlyTheCaseOfItsOwnName() {
            givenWorkflow(todo, progress, done);

            workflowService.updateState(PROJECT_UUID, todo.getUuid(), request("TO DO", true, false));

            assertThat(todo.getName()).isEqualTo("TO DO");
        }

        @Test
        void updateState_shouldMoveTheInitialFlagFromThePreviousInitialState() {
            givenWorkflow(todo, progress, done);

            workflowService.updateState(PROJECT_UUID, progress.getUuid(), request("In Progress", true, false));

            assertThat(List.of(todo, progress, done))
                    .filteredOn(WorkflowState::isInitialState)
                    .containsExactly(progress);
        }

        @Test
        void updateState_shouldRemoveTheFinalFlag_whenAnotherStateIsFinal() {
            progress.setFinalState(true);
            givenWorkflow(todo, progress, done);

            workflowService.updateState(PROJECT_UUID, done.getUuid(), request("Done", false, false));

            assertThat(done.isFinalState()).isFalse();
        }

        @Test
        void updateState_shouldThrowWorkflowStateAlreadyExistsException_whenTheNameBelongsToAnotherState() {
            givenWorkflow(todo, progress, done);

            assertError(() -> workflowService.updateState(PROJECT_UUID, progress.getUuid(), request("DONE", false, false)),
                    WorkflowStateAlreadyExistsException.class, TaskduleExceptionCodes.Model.WorkflowState.ALREADY_EXISTS,
                    Map.of("value", "DONE"));
            assertThat(progress.getName()).isEqualTo("In Progress");
            verifyNothingSaved();
        }

        @Test
        void updateState_shouldThrowInitialStateException_whenTheInitialFlagIsRemovedFromTheInitialState() {
            givenWorkflow(todo, progress, done);

            assertError(() -> workflowService.updateState(PROJECT_UUID, todo.getUuid(), request("To Do", false, false)),
                    InitialStateException.class, TaskduleExceptionCodes.Model.WorkflowState.INITIAL_REQUIRED);
            assertThat(todo.isInitialState()).isTrue();
            verifyNothingSaved();
        }

        @Test
        void updateState_shouldThrowFinalStateException_whenTheFinalFlagIsRemovedFromTheLastFinalState() {
            givenWorkflow(todo, progress, done);

            assertError(() -> workflowService.updateState(PROJECT_UUID, done.getUuid(), request("Done", false, false)),
                    FinalStateException.class, TaskduleExceptionCodes.Model.WorkflowState.LAST_FINAL);
            assertThat(done.isFinalState()).isTrue();
            verifyNothingSaved();
        }

        @Test
        void updateState_shouldThrowFinalStateException_whenTheLastFinalStateBecomesInitial() {
            givenWorkflow(todo, progress, done);

            assertError(() -> workflowService.updateState(PROJECT_UUID, done.getUuid(), request("Done", true, false)),
                    FinalStateException.class, TaskduleExceptionCodes.Model.WorkflowState.LAST_FINAL);
            assertThat(todo.isInitialState()).isTrue();
            verifyNothingSaved();
        }

        @Test
        void updateState_shouldThrowInitialFinalStateException_whenTheStateBecomesBothInitialAndFinal() {
            givenWorkflow(todo, progress, done);

            assertError(() -> workflowService.updateState(PROJECT_UUID, progress.getUuid(), request("In Progress", true, true)),
                    InitialFinalStateException.class, TaskduleExceptionCodes.Model.WorkflowState.INITIAL_AND_FINAL);
            verifyNothingSaved();
        }

        @Test
        void updateState_shouldThrowWorkflowStateNotFoundException_whenTheStateIsNotInTheProject() {
            givenWorkflow(todo, progress, done);

            assertError(() -> workflowService.updateState(PROJECT_UUID, UNKNOWN_UUID, request("Review", false, false)),
                    WorkflowStateNotFoundException.class, TaskduleExceptionCodes.Model.WorkflowState.NOT_FOUND);
            verifyNothingSaved();
        }
    }

    @Nested
    class DeleteState {

        @Test
        void deleteState_shouldDeleteTheStateWithItsTransitions() {
            givenWorkflow(todo, progress, done);

            workflowService.deleteState(PROJECT_UUID, progress.getUuid());

            verify(workflowStateRepository).delete(progress);
            assertThat(todo.getTargets()).isEmpty();
        }

        @Test
        void deleteState_shouldDeleteAFinalState_whenAnotherStateIsFinal() {
            progress.setFinalState(true);
            givenWorkflow(todo, progress, done);

            workflowService.deleteState(PROJECT_UUID, done.getUuid());

            verify(workflowStateRepository).delete(done);
            assertThat(progress.getTargets()).containsExactly(todo);
        }

        @Test
        void deleteState_shouldThrowInitialStateException_whenTheStateIsInitial() {
            givenWorkflow(todo, progress, done);

            assertError(() -> workflowService.deleteState(PROJECT_UUID, todo.getUuid()),
                    InitialStateException.class, TaskduleExceptionCodes.Model.WorkflowState.INITIAL_NOT_DELETABLE);
            verifyNothingDeleted();
        }

        @Test
        void deleteState_shouldThrowFinalStateException_whenTheStateIsTheLastFinalState() {
            givenWorkflow(todo, progress, done);

            assertError(() -> workflowService.deleteState(PROJECT_UUID, done.getUuid()),
                    FinalStateException.class, TaskduleExceptionCodes.Model.WorkflowState.LAST_FINAL);
            assertThat(progress.getTargets()).contains(done);
            verifyNothingDeleted();
        }

        @Test
        void deleteState_shouldThrowWorkflowStateNotFoundException_whenTheStateIsNotInTheProject() {
            givenWorkflow(todo, progress, done);

            assertError(() -> workflowService.deleteState(PROJECT_UUID, UNKNOWN_UUID),
                    WorkflowStateNotFoundException.class, TaskduleExceptionCodes.Model.WorkflowState.NOT_FOUND);
            verifyNothingDeleted();
        }
    }

    @Nested
    class ReorderStates {

        @Test
        void reorderStates_shouldSetThePositionsInTheGivenOrder() {
            givenWorkflow(todo, progress, done);

            workflowService.reorderStates(PROJECT_UUID, order(done, todo, progress));

            assertThat(List.of(done, todo, progress)).extracting(WorkflowState::getPosition).containsExactly(0, 1, 2);
        }

        @Test
        void reorderStates_shouldThrowInvalidStateOrderException_whenAStateIsMissing() {
            givenWorkflow(todo, progress, done);

            assertInvalidOrder(new WorkflowStateOrderRequestDTO().stateIds(List.of(done.getUuid(), todo.getUuid())));
        }

        @Test
        void reorderStates_shouldThrowInvalidStateOrderException_whenAStateIsRepeated() {
            givenWorkflow(todo, progress, done);

            assertInvalidOrder(new WorkflowStateOrderRequestDTO()
                    .stateIds(List.of(done.getUuid(), todo.getUuid(), todo.getUuid())));
        }

        @Test
        void reorderStates_shouldThrowInvalidStateOrderException_whenAStateIsNotInTheProject() {
            givenWorkflow(todo, progress, done);

            assertInvalidOrder(new WorkflowStateOrderRequestDTO()
                    .stateIds(List.of(done.getUuid(), todo.getUuid(), UNKNOWN_UUID)));
        }

        private void assertInvalidOrder(WorkflowStateOrderRequestDTO request) {
            assertError(() -> workflowService.reorderStates(PROJECT_UUID, request),
                    InvalidStateOrderException.class, TaskduleExceptionCodes.Model.WorkflowState.INVALID_ORDER);
            assertThat(List.of(todo, progress, done)).extracting(WorkflowState::getPosition).containsExactly(0, 1, 2);
            verifyNothingSaved();
        }
    }

    @Nested
    class UpdateTransitions {

        @Test
        void updateTransitions_shouldReplaceAllTheTransitions() {
            givenWorkflow(todo, progress, done);

            workflowService.updateTransitions(PROJECT_UUID, transitions(transition(todo, done), transition(done, todo)));

            assertThat(todo.getTargets()).containsExactly(done);
            assertThat(progress.getTargets()).isEmpty();
            assertThat(done.getTargets()).containsExactly(todo);
        }

        @Test
        void updateTransitions_shouldThrowInvalidTransitionException_whenAStateIsNotInTheProject() {
            givenWorkflow(todo, progress, done);

            assertInvalidTransitions(transitions(transition(todo, done), new WorkflowTransitionDTO()
                            .from(todo.getUuid()).to(UNKNOWN_UUID)),
                    TaskduleExceptionCodes.Model.WorkflowTransition.UNKNOWN_STATE);
        }

        @Test
        void updateTransitions_shouldThrowInvalidTransitionException_whenATransitionPointsToItsOwnState() {
            givenWorkflow(todo, progress, done);

            assertInvalidTransitions(transitions(transition(todo, done), transition(done, done)),
                    TaskduleExceptionCodes.Model.WorkflowTransition.SELF_LOOP);
        }

        @Test
        void updateTransitions_shouldThrowInvalidTransitionException_whenATransitionIsRepeated() {
            givenWorkflow(todo, progress, done);

            assertInvalidTransitions(transitions(transition(todo, done), transition(todo, done)),
                    TaskduleExceptionCodes.Model.WorkflowTransition.DUPLICATE);
        }

        private void assertInvalidTransitions(WorkflowTransitionsRequestDTO request, String errorCode) {
            assertError(() -> workflowService.updateTransitions(PROJECT_UUID, request),
                    InvalidTransitionException.class, errorCode);
            assertThat(todo.getTargets()).containsExactly(progress);
            assertThat(progress.getTargets()).containsExactlyInAnyOrder(todo, done);
            verifyNothingSaved();
        }
    }

    private void givenWorkflow(WorkflowState... states) {
        when(projectRepository.findByUuidAndDeletedOnIsNull(PROJECT_UUID)).thenReturn(Optional.of(project));
        when(workflowStateRepository.findByProjectOrderByPosition(project)).thenReturn(List.of(states));
    }

    private void givenSaveReturnsTheState() {
        when(workflowStateRepository.save(any())).then(returnsFirstArg());
    }

    private WorkflowState created() {
        ArgumentCaptor<WorkflowState> created = ArgumentCaptor.forClass(WorkflowState.class);
        verify(workflowStateRepository).save(created.capture());
        return created.getValue();
    }

    private void verifyNothingSaved() {
        verify(workflowStateRepository, never()).save(any());
        verifyNoInteractions(workflowMapper);
    }

    private void verifyNothingDeleted() {
        verify(workflowStateRepository, never()).delete(any());
        verifyNothingSaved();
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

    private static WorkflowStateRequestDTO request(String name, boolean initialState, boolean finalState) {
        return new WorkflowStateRequestDTO().name(name).initialState(initialState).finalState(finalState);
    }

    private static WorkflowStateOrderRequestDTO order(WorkflowState... states) {
        return new WorkflowStateOrderRequestDTO().stateIds(Stream.of(states).map(WorkflowState::getUuid).toList());
    }

    private static WorkflowTransitionDTO transition(WorkflowState from, WorkflowState to) {
        return new WorkflowTransitionDTO().from(from.getUuid()).to(to.getUuid());
    }

    private static WorkflowTransitionsRequestDTO transitions(WorkflowTransitionDTO... transitions) {
        return new WorkflowTransitionsRequestDTO().transitions(List.of(transitions));
    }

    private static WorkflowState copyNamed(Collection<WorkflowState> copies, String name) {
        return copies.stream()
                .filter(copy -> copy.getName().equals(name))
                .findFirst()
                .orElseThrow();
    }
}
