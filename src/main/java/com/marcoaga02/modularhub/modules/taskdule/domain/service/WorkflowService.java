package com.marcoaga02.modularhub.modules.taskdule.domain.service;

import com.marcoaga02.modularhub.core.domain.model.Language;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.WorkflowResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.WorkflowStateOrderRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.WorkflowStateRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.WorkflowStateResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.WorkflowTransitionDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.WorkflowTransitionsRequestDTO;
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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

@Service
public class WorkflowService {

    private final DefaultWorkflowStateRepository defaultWorkflowStateRepository;

    private final WorkflowStateRepository workflowStateRepository;

    private final ProjectRepository projectRepository;

    private final WorkflowMapper workflowMapper;

    public WorkflowService(DefaultWorkflowStateRepository defaultWorkflowStateRepository,
                           WorkflowStateRepository workflowStateRepository, ProjectRepository projectRepository,
                           WorkflowMapper workflowMapper) {
        this.defaultWorkflowStateRepository = defaultWorkflowStateRepository;
        this.workflowStateRepository = workflowStateRepository;
        this.projectRepository = projectRepository;
        this.workflowMapper = workflowMapper;
    }

    @Transactional
    public void copyDefaultWorkflow(Project project, Language language) {
        Map<DefaultWorkflowState, WorkflowState> copies = defaultWorkflowStateRepository.findAll().stream()
                .collect(Collectors.toMap(Function.identity(), source -> copy(source, project, language)));

        copies.forEach((source, copy) ->
                source.getTargets().forEach(target -> copy.getTargets().add(copies.get(target))));

        workflowStateRepository.saveAll(copies.values());
    }

    @Transactional(readOnly = true)
    public WorkflowResponseDTO getWorkflow(String projectUuid) {
        return workflowMapper.toDto(findStates(findProjectOrElseThrow(projectUuid)));
    }

    @Transactional
    public WorkflowStateResponseDTO createState(String projectUuid, WorkflowStateRequestDTO dto) {
        Project project = findProjectOrElseThrow(projectUuid);
        List<WorkflowState> states = findStates(project);

        WorkflowState state = new WorkflowState();
        state.setProject(project);
        state.setPosition(states.isEmpty() ? 0 : states.getLast().getPosition() + 1);
        apply(dto, state, states);

        return workflowMapper.toStateDto(workflowStateRepository.save(state));
    }

    @Transactional
    public WorkflowStateResponseDTO updateState(String projectUuid, String stateUuid, WorkflowStateRequestDTO dto) {
        List<WorkflowState> states = findStates(findProjectOrElseThrow(projectUuid));
        WorkflowState state = findStateOrElseThrow(states, stateUuid);

        apply(dto, state, states);

        return workflowMapper.toStateDto(state);
    }

    @Transactional
    public void deleteState(String projectUuid, String stateUuid) {
        List<WorkflowState> states = findStates(findProjectOrElseThrow(projectUuid));
        WorkflowState state = findStateOrElseThrow(states, stateUuid);

        if (state.isInitialState()) {
            throw InitialStateException.notDeletable();
        }

        if (state.isFinalState()) {
            checkAnotherFinalStateExists(states, state);
        }

        states.forEach(other -> other.getTargets().remove(state));
        workflowStateRepository.delete(state);
    }

    @Transactional
    public void reorderStates(String projectUuid, WorkflowStateOrderRequestDTO dto) {
        Map<String, WorkflowState> statesByUuid = byUuid(findStates(findProjectOrElseThrow(projectUuid)));
        List<String> order = dto.getStateIds();

        if (order.size() != statesByUuid.size() || !statesByUuid.keySet().equals(new HashSet<>(order))) {
            throw new InvalidStateOrderException();
        }

        List<WorkflowState> states = order.stream().map(statesByUuid::get).toList();
        IntStream.range(0, states.size()).forEach(position -> states.get(position).setPosition(position));
    }

    @Transactional
    public void updateTransitions(String projectUuid, WorkflowTransitionsRequestDTO dto) {
        List<WorkflowState> states = findStates(findProjectOrElseThrow(projectUuid));
        Map<String, WorkflowState> statesByUuid = byUuid(states);
        checkTransitions(dto.getTransitions(), statesByUuid);

        states.forEach(state -> state.getTargets().clear());
        dto.getTransitions().forEach(transition -> statesByUuid.get(transition.getFrom()).getTargets()
                .add(statesByUuid.get(transition.getTo())));
    }

    private Project findProjectOrElseThrow(String uuid) {
        return projectRepository.findByUuidAndDeletedOnIsNull(uuid)
                .orElseThrow(() -> new ProjectNotFoundException(uuid));
    }

    private List<WorkflowState> findStates(Project project) {
        return workflowStateRepository.findByProjectOrderByPosition(project);
    }

    private static WorkflowState findStateOrElseThrow(List<WorkflowState> states, String uuid) {
        return states.stream()
                .filter(state -> state.getUuid().equals(uuid))
                .findFirst()
                .orElseThrow(() -> new WorkflowStateNotFoundException(uuid));
    }

    private static Map<String, WorkflowState> byUuid(List<WorkflowState> states) {
        return states.stream().collect(Collectors.toMap(WorkflowState::getUuid, Function.identity()));
    }

    private static void apply(WorkflowStateRequestDTO dto, WorkflowState state, List<WorkflowState> states) {
        String name = dto.getName().strip();
        boolean initialState = dto.getInitialState();
        boolean finalState = dto.getFinalState();

        if (initialState && finalState) {
            throw new InitialFinalStateException();
        }

        if (states.stream().anyMatch(other -> !other.equals(state) && other.getName().equalsIgnoreCase(name))) {
            throw new WorkflowStateAlreadyExistsException(name);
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

        state.setName(name);
        state.setInitialState(initialState);
        state.setFinalState(finalState);
    }

    private static void checkAnotherFinalStateExists(List<WorkflowState> states, WorkflowState state) {
        if (states.stream().noneMatch(other -> !other.equals(state) && other.isFinalState())) {
            throw new FinalStateException();
        }
    }

    private static void checkTransitions(List<WorkflowTransitionDTO> transitions,
                                         Map<String, WorkflowState> statesByUuid) {
        Set<WorkflowTransitionDTO> checked = new HashSet<>();

        for (WorkflowTransitionDTO transition : transitions) {
            if (!statesByUuid.containsKey(transition.getFrom()) || !statesByUuid.containsKey(transition.getTo())) {
                throw InvalidTransitionException.unknownState();
            }

            if (transition.getFrom().equals(transition.getTo())) {
                throw InvalidTransitionException.selfLoop();
            }

            if (!checked.add(transition)) {
                throw InvalidTransitionException.duplicate();
            }
        }
    }

    private static WorkflowState copy(DefaultWorkflowState source, Project project, Language language) {
        WorkflowState state = new WorkflowState();
        state.setProject(project);
        state.setName(source.getName(language));
        state.setPosition(source.getPosition());
        state.setInitialState(source.isInitialState());
        state.setFinalState(source.isFinalState());
        return state;
    }
}
