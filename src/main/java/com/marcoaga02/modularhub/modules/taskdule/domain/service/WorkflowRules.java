package com.marcoaga02.modularhub.modules.taskdule.domain.service;

import com.marcoaga02.modularhub.modules.taskdule.api.dto.WorkflowTransitionDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.workflow.FinalStateException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.workflow.InitialFinalStateException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.workflow.InitialStateException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.workflow.InvalidStateOrderException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.workflow.InvalidTransitionException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.workflow.WorkflowStateAlreadyExistsException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.workflow.WorkflowStateNotFoundException;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.WorkflowNode;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

public final class WorkflowRules {

    private WorkflowRules() {
    }

    public static <S extends WorkflowNode<S>> S findStateOrElseThrow(List<S> states, String uuid) {
        return states.stream()
                .filter(state -> state.getUuid().equals(uuid))
                .findFirst()
                .orElseThrow(() -> new WorkflowStateNotFoundException(uuid));
    }

    public static <S extends WorkflowNode<S>> S findInitialState(List<S> states) {
        return states.stream().filter(WorkflowNode::isInitialState).findFirst().orElseThrow();
    }

    public static <S extends WorkflowNode<S>> int nextPosition(List<S> states) {
        return states.isEmpty() ? 0 : states.getLast().getPosition() + 1;
    }

    public static <S extends WorkflowNode<S>> void checkNameIsFree(List<S> states, S state, Function<S, String> nameOf,
                                                                   String name) {
        if (states.stream().anyMatch(other -> !other.equals(state) && nameOf.apply(other).equalsIgnoreCase(name))) {
            throw new WorkflowStateAlreadyExistsException(name);
        }
    }

    public static <S extends WorkflowNode<S>> void applyFlags(List<S> states, S state, boolean initialState,
                                                              boolean finalState) {
        if (initialState && finalState) {
            throw new InitialFinalStateException();
        }

        if (state.isInitialState() && !initialState) {
            throw InitialStateException.required();
        }

        if (state.isFinalState() && !finalState) {
            checkAnotherFinalStateExists(states, state);
        }

        if (initialState) {
            states.forEach(other -> other.setInitialState(false));
        }

        state.setInitialState(initialState);
        state.setFinalState(finalState);
    }

    public static <S extends WorkflowNode<S>> void detach(List<S> states, S state) {
        if (state.isInitialState()) {
            throw InitialStateException.notDeletable();
        }

        if (state.isFinalState()) {
            checkAnotherFinalStateExists(states, state);
        }

        states.forEach(other -> other.getTargets().remove(state));
    }

    public static <S extends WorkflowNode<S>> void reorder(List<S> states, List<String> order) {
        Map<String, S> statesByUuid = byUuid(states);

        if (order.size() != statesByUuid.size() || !statesByUuid.keySet().equals(new HashSet<>(order))) {
            throw new InvalidStateOrderException();
        }

        IntStream.range(0, order.size()).forEach(position -> statesByUuid.get(order.get(position))
                .setPosition(position));
    }

    public static <S extends WorkflowNode<S>> void replaceTransitions(List<S> states,
                                                                      Set<WorkflowTransitionDTO> transitions) {
        Map<String, S> statesByUuid = byUuid(states);

        for (WorkflowTransitionDTO transition : transitions) {
            if (!statesByUuid.containsKey(transition.getFrom()) || !statesByUuid.containsKey(transition.getTo())) {
                throw InvalidTransitionException.unknownState();
            }

            if (transition.getFrom().equals(transition.getTo())) {
                throw InvalidTransitionException.selfLoop();
            }
        }

        states.forEach(state -> state.getTargets().clear());
        transitions.forEach(transition -> statesByUuid.get(transition.getFrom()).getTargets()
                .add(statesByUuid.get(transition.getTo())));
    }

    private static <S extends WorkflowNode<S>> void checkAnotherFinalStateExists(List<S> states, S state) {
        if (states.stream().noneMatch(other -> !other.equals(state) && other.isFinalState())) {
            throw new FinalStateException();
        }
    }

    private static <S extends WorkflowNode<S>> Map<String, S> byUuid(List<S> states) {
        return states.stream().collect(Collectors.toMap(WorkflowNode::getUuid, Function.identity()));
    }
}
