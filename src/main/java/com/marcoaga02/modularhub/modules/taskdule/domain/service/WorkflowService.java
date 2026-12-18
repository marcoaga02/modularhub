package com.marcoaga02.modularhub.modules.taskdule.domain.service;

import com.marcoaga02.modularhub.core.domain.model.Language;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.DefaultWorkflowState;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.Project;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.WorkflowState;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.DefaultWorkflowStateRepository;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.WorkflowStateRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class WorkflowService {

    private final DefaultWorkflowStateRepository defaultWorkflowStateRepository;

    private final WorkflowStateRepository workflowStateRepository;

    public WorkflowService(DefaultWorkflowStateRepository defaultWorkflowStateRepository,
                           WorkflowStateRepository workflowStateRepository) {
        this.defaultWorkflowStateRepository = defaultWorkflowStateRepository;
        this.workflowStateRepository = workflowStateRepository;
    }

    @Transactional
    public void copyDefaultWorkflow(Project project, Language language) {
        Map<DefaultWorkflowState, WorkflowState> copies = defaultWorkflowStateRepository.findAll().stream()
                .collect(Collectors.toMap(Function.identity(), source -> copy(source, project, language)));

        copies.forEach((source, copy) ->
                source.getTargets().forEach(target -> copy.getTargets().add(copies.get(target))));

        workflowStateRepository.saveAll(copies.values());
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
