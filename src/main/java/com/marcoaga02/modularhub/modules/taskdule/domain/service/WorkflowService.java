package com.marcoaga02.modularhub.modules.taskdule.domain.service;

import com.marcoaga02.modularhub.core.domain.model.Language;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.WorkflowResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.WorkflowStateOrderRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.WorkflowStateRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.WorkflowStateResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.WorkflowTransitionsRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.workflow.TargetStateException;
import com.marcoaga02.modularhub.modules.taskdule.api.mapper.WorkflowMapper;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.DefaultWorkflowState;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.Project;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.ProjectPermission;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.WorkflowState;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.DefaultWorkflowStateRepository;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.StateTaskCount;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.TaskRepository;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.WorkflowStateRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class WorkflowService {

    private final DefaultWorkflowStateRepository defaultWorkflowStateRepository;

    private final WorkflowStateRepository workflowStateRepository;

    private final ProjectAccessService projectAccessService;

    private final TaskRepository taskRepository;

    private final WorkflowMapper workflowMapper;

    public WorkflowService(DefaultWorkflowStateRepository defaultWorkflowStateRepository,
                           WorkflowStateRepository workflowStateRepository,
                           ProjectAccessService projectAccessService, TaskRepository taskRepository,
                           WorkflowMapper workflowMapper) {
        this.defaultWorkflowStateRepository = defaultWorkflowStateRepository;
        this.workflowStateRepository = workflowStateRepository;
        this.projectAccessService = projectAccessService;
        this.taskRepository = taskRepository;
        this.workflowMapper = workflowMapper;
    }

    @Transactional
    public void copyDefaultWorkflow(Project project, Language language) {
        Map<DefaultWorkflowState, WorkflowState> copies = defaultWorkflowStateRepository.findAllByOrderByPosition()
                .stream()
                .collect(Collectors.toMap(Function.identity(), source -> copy(source, project, language)));

        copies.forEach((source, copy) ->
                source.getTargets().forEach(target -> copy.getTargets().add(copies.get(target))));

        workflowStateRepository.saveAll(copies.values());
    }

    @Transactional(readOnly = true)
    public WorkflowResponseDTO getWorkflow(String projectUuid) {
        Project project = projectAccessService.getVisibleProject(projectUuid);
        Map<String, Long> taskCounts = taskRepository.countTasksByState(project).stream()
                .collect(Collectors.toMap(StateTaskCount::stateUuid, StateTaskCount::taskCount));

        return workflowMapper.toDto(findStates(project), taskCounts);
    }

    @Transactional
    public WorkflowStateResponseDTO createState(String projectUuid, WorkflowStateRequestDTO dto) {
        Project project = getManageableProject(projectUuid);
        List<WorkflowState> states = findStates(project);

        WorkflowState state = new WorkflowState();
        state.setProject(project);
        state.setPosition(WorkflowRules.nextPosition(states));
        apply(dto, state, states);

        return workflowMapper.toStateDto(workflowStateRepository.save(state), 0L);
    }

    @Transactional
    public WorkflowStateResponseDTO updateState(String projectUuid, String stateUuid, WorkflowStateRequestDTO dto) {
        List<WorkflowState> states = findStates(getManageableProject(projectUuid));
        WorkflowState state = WorkflowRules.findStateOrElseThrow(states, stateUuid);

        apply(dto, state, states);

        return workflowMapper.toStateDto(state, taskRepository.countByStateAndDeletedOnIsNull(state));
    }

    @Transactional
    public void deleteState(String projectUuid, String stateUuid, String targetStateUuid) {
        List<WorkflowState> states = findStates(
                projectAccessService.getAuthorizedProjectWithLock(projectUuid, ProjectPermission.WORKFLOW_MANAGE));
        WorkflowState state = WorkflowRules.findStateOrElseThrow(states, stateUuid);

        WorkflowRules.detach(states, state);

        WorkflowState target = taskRepository.existsByStateAndDeletedOnIsNull(state)
                ? findTargetStateOrElseThrow(states, state, targetStateUuid)
                : WorkflowRules.findInitialState(states);
        taskRepository.moveToState(state, target);

        workflowStateRepository.delete(state);
    }

    @Transactional
    public void reorderStates(String projectUuid, WorkflowStateOrderRequestDTO dto) {
        List<WorkflowState> states = findStates(getManageableProject(projectUuid));

        WorkflowRules.reorder(states, dto.getStateIds());
    }

    @Transactional
    public void updateTransitions(String projectUuid, WorkflowTransitionsRequestDTO dto) {
        List<WorkflowState> states = findStates(getManageableProject(projectUuid));

        WorkflowRules.replaceTransitions(states, dto.getTransitions());
    }

    private static WorkflowState findTargetStateOrElseThrow(List<WorkflowState> states, WorkflowState state,
                                                            String targetStateUuid) {
        if (targetStateUuid == null) {
            throw TargetStateException.required();
        }

        return states.stream()
                .filter(target -> !target.equals(state) && target.getUuid().equals(targetStateUuid))
                .findFirst()
                .orElseThrow(TargetStateException::invalid);
    }

    private Project getManageableProject(String projectUuid) {
        return projectAccessService.getAuthorizedProject(projectUuid, ProjectPermission.WORKFLOW_MANAGE);
    }

    private List<WorkflowState> findStates(Project project) {
        return workflowStateRepository.findByProjectOrderByPosition(project);
    }

    private static void apply(WorkflowStateRequestDTO dto, WorkflowState state, List<WorkflowState> states) {
        String name = dto.getName().strip();

        WorkflowRules.checkNameIsFree(states, state, WorkflowState::getName, name);
        WorkflowRules.applyFlags(states, state, dto.getInitialState(), dto.getFinalState());
        state.setName(name);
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
