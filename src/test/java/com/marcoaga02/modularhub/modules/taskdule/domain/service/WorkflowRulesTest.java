package com.marcoaga02.modularhub.modules.taskdule.domain.service;

import com.marcoaga02.modularhub.core.api.exception.ApplicationException;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.WorkflowTransitionDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.TaskduleExceptionCodes;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.workflow.FinalStateException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.workflow.InitialFinalStateException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.workflow.InitialStateException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.workflow.InvalidStateOrderException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.workflow.InvalidTransitionException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.workflow.WorkflowStateAlreadyExistsException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.workflow.WorkflowStateNotFoundException;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.WorkflowState;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static com.marcoaga02.modularhub.fixture.WorkflowFixtures.state;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class WorkflowRulesTest {

    private static final String UNKNOWN_UUID = "unknown-uuid";

    private WorkflowState todo;

    private WorkflowState progress;

    private WorkflowState done;

    private List<WorkflowState> states;

    @BeforeEach
    void setUp() {
        todo = state(null, "To Do", 0);
        todo.setInitialState(true);
        progress = state(null, "In Progress", 1);
        done = state(null, "Done", 2);
        done.setFinalState(true);
        todo.getTargets().add(progress);
        progress.getTargets().addAll(List.of(todo, done));
        states = List.of(todo, progress, done);
    }

    @Nested
    class FindStateOrElseThrow {

        @Test
        void findStateOrElseThrow_shouldReturnTheStateWithTheUuid() {
            assertThat(WorkflowRules.findStateOrElseThrow(states, progress.getUuid())).isSameAs(progress);
        }

        @Test
        void findStateOrElseThrow_shouldThrowWorkflowStateNotFoundException_whenNoStateHasTheUuid() {
            assertError(() -> WorkflowRules.findStateOrElseThrow(states, UNKNOWN_UUID),
                    WorkflowStateNotFoundException.class, TaskduleExceptionCodes.Model.WorkflowState.NOT_FOUND);
        }
    }

    @Nested
    class FindInitialState {

        @Test
        void findInitialState_shouldReturnTheInitialStateWhateverItsPosition() {
            assertThat(WorkflowRules.findInitialState(states.reversed())).isSameAs(todo);
        }
    }

    @Nested
    class NextPosition {

        @Test
        void nextPosition_shouldFollowTheLastState() {
            assertThat(WorkflowRules.nextPosition(states)).isEqualTo(3);
        }

        @Test
        void nextPosition_shouldBeZero_whenThereAreNoStates() {
            assertThat(WorkflowRules.nextPosition(List.<WorkflowState>of())).isZero();
        }
    }

    @Nested
    class CheckNameIsFree {

        @Test
        void checkNameIsFree_shouldPass_whenOnlyTheStateItselfHasTheName() {
            assertThatCode(() -> WorkflowRules.checkNameIsFree(states, todo, WorkflowState::getName, "TO DO"))
                    .doesNotThrowAnyException();
        }

        @Test
        void checkNameIsFree_shouldThrowWorkflowStateAlreadyExistsException_whenAnotherStateHasTheNameInAnyCase() {
            assertError(() -> WorkflowRules.checkNameIsFree(states, progress, WorkflowState::getName, "done"),
                    WorkflowStateAlreadyExistsException.class,
                    TaskduleExceptionCodes.Model.WorkflowState.ALREADY_EXISTS,
                    Map.of("value", "done"));
        }
    }

    @Nested
    class ApplyFlags {

        @Test
        void applyFlags_shouldSetTheFlagsOfTheState() {
            WorkflowRules.applyFlags(states, progress, false, true);

            assertThat(progress)
                    .extracting(WorkflowState::isInitialState, WorkflowState::isFinalState)
                    .containsExactly(false, true);
        }

        @Test
        void applyFlags_shouldMoveTheInitialFlagFromThePreviousInitialState() {
            WorkflowRules.applyFlags(states, progress, true, false);

            assertThat(states).filteredOn(WorkflowState::isInitialState).containsExactly(progress);
        }

        @Test
        void applyFlags_shouldRemoveTheFinalFlag_whenAnotherStateIsFinal() {
            progress.setFinalState(true);

            WorkflowRules.applyFlags(states, done, false, false);

            assertThat(done.isFinalState()).isFalse();
        }

        @Test
        void applyFlags_shouldThrowInitialFinalStateException_whenTheStateBecomesBothInitialAndFinal() {
            assertError(() -> WorkflowRules.applyFlags(states, progress, true, true),
                    InitialFinalStateException.class, TaskduleExceptionCodes.Model.WorkflowState.INITIAL_AND_FINAL);
            assertThat(progress.isInitialState()).isFalse();
        }

        @Test
        void applyFlags_shouldThrowInitialStateException_whenTheInitialFlagIsRemovedFromTheInitialState() {
            assertError(() -> WorkflowRules.applyFlags(states, todo, false, false),
                    InitialStateException.class, TaskduleExceptionCodes.Model.WorkflowState.INITIAL_REQUIRED);
            assertThat(todo.isInitialState()).isTrue();
        }

        @Test
        void applyFlags_shouldThrowFinalStateException_whenTheFinalFlagIsRemovedFromTheLastFinalState() {
            assertError(() -> WorkflowRules.applyFlags(states, done, false, false),
                    FinalStateException.class, TaskduleExceptionCodes.Model.WorkflowState.LAST_FINAL);
            assertThat(done.isFinalState()).isTrue();
        }

        @Test
        void applyFlags_shouldThrowFinalStateException_whenTheLastFinalStateBecomesInitial() {
            assertError(() -> WorkflowRules.applyFlags(states, done, true, false),
                    FinalStateException.class, TaskduleExceptionCodes.Model.WorkflowState.LAST_FINAL);
            assertThat(todo.isInitialState()).isTrue();
        }
    }

    @Nested
    class Detach {

        @Test
        void detach_shouldRemoveTheTransitionsToTheState() {
            WorkflowRules.detach(states, progress);

            assertThat(todo.getTargets()).isEmpty();
        }

        @Test
        void detach_shouldAcceptAFinalState_whenAnotherStateIsFinal() {
            progress.setFinalState(true);

            WorkflowRules.detach(states, done);

            assertThat(progress.getTargets()).containsExactly(todo);
        }

        @Test
        void detach_shouldThrowInitialStateException_whenTheStateIsInitial() {
            assertError(() -> WorkflowRules.detach(states, todo),
                    InitialStateException.class, TaskduleExceptionCodes.Model.WorkflowState.INITIAL_NOT_DELETABLE);
            assertThat(progress.getTargets()).contains(todo);
        }

        @Test
        void detach_shouldThrowFinalStateException_whenTheStateIsTheLastFinalState() {
            assertError(() -> WorkflowRules.detach(states, done),
                    FinalStateException.class, TaskduleExceptionCodes.Model.WorkflowState.LAST_FINAL);
            assertThat(progress.getTargets()).contains(done);
        }
    }

    @Nested
    class Reorder {

        @Test
        void reorder_shouldSetThePositionsInTheGivenOrder() {
            WorkflowRules.reorder(states, List.of(done.getUuid(), todo.getUuid(), progress.getUuid()));

            assertThat(List.of(done, todo, progress)).extracting(WorkflowState::getPosition).containsExactly(0, 1, 2);
        }

        @Test
        void reorder_shouldThrowInvalidStateOrderException_whenAStateIsMissing() {
            assertInvalidOrder(List.of(done.getUuid(), todo.getUuid()));
        }

        @Test
        void reorder_shouldThrowInvalidStateOrderException_whenAStateIsRepeated() {
            assertInvalidOrder(List.of(done.getUuid(), todo.getUuid(), todo.getUuid()));
        }

        @Test
        void reorder_shouldThrowInvalidStateOrderException_whenAStateIsUnknown() {
            assertInvalidOrder(List.of(done.getUuid(), todo.getUuid(), UNKNOWN_UUID));
        }

        private void assertInvalidOrder(List<String> order) {
            assertError(() -> WorkflowRules.reorder(states, order),
                    InvalidStateOrderException.class, TaskduleExceptionCodes.Model.WorkflowState.INVALID_ORDER);
            assertThat(states).extracting(WorkflowState::getPosition).containsExactly(0, 1, 2);
        }
    }

    @Nested
    class ReplaceTransitions {

        @Test
        void replaceTransitions_shouldReplaceAllTheTransitions() {
            WorkflowRules.replaceTransitions(states, Set.of(transition(todo, done), transition(done, todo)));

            assertThat(todo.getTargets()).containsExactly(done);
            assertThat(progress.getTargets()).isEmpty();
            assertThat(done.getTargets()).containsExactly(todo);
        }

        @Test
        void replaceTransitions_shouldThrowInvalidTransitionException_whenAStateIsUnknown() {
            assertInvalidTransitions(Set.of(transition(todo, done),
                            new WorkflowTransitionDTO().from(todo.getUuid()).to(UNKNOWN_UUID)),
                    TaskduleExceptionCodes.Model.WorkflowTransition.UNKNOWN_STATE);
        }

        @Test
        void replaceTransitions_shouldThrowInvalidTransitionException_whenTheSourceIsUnknown() {
            assertInvalidTransitions(Set.of(new WorkflowTransitionDTO().from(UNKNOWN_UUID).to(todo.getUuid())),
                    TaskduleExceptionCodes.Model.WorkflowTransition.UNKNOWN_STATE);
        }

        @Test
        void replaceTransitions_shouldThrowInvalidTransitionException_whenATransitionPointsToItsOwnState() {
            assertInvalidTransitions(Set.of(transition(todo, done), transition(done, done)),
                    TaskduleExceptionCodes.Model.WorkflowTransition.SELF_LOOP);
        }

        private void assertInvalidTransitions(Set<WorkflowTransitionDTO> transitions, String errorCode) {
            assertError(() -> WorkflowRules.replaceTransitions(states, transitions),
                    InvalidTransitionException.class, errorCode);
            assertThat(todo.getTargets()).containsExactly(progress);
            assertThat(progress.getTargets()).containsExactlyInAnyOrder(todo, done);
        }
    }

    private static WorkflowTransitionDTO transition(WorkflowState from, WorkflowState to) {
        return new WorkflowTransitionDTO().from(from.getUuid()).to(to.getUuid());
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
}
