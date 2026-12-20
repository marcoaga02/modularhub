package com.marcoaga02.modularhub.modules.taskdule.domain.service;

import com.marcoaga02.modularhub.core.util.TranslationUtils;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.DefaultWorkflowResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.DefaultWorkflowStateRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.DefaultWorkflowStateResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.WorkflowStateOrderRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.WorkflowTransitionsRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.workflow.InvalidWorkflowStateTranslationsException;
import com.marcoaga02.modularhub.modules.taskdule.api.mapper.WorkflowMapper;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.DefaultWorkflowState;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.DefaultWorkflowStateTranslation;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.DefaultWorkflowStateRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class DefaultWorkflowService {

    private final DefaultWorkflowStateRepository defaultWorkflowStateRepository;

    private final WorkflowMapper workflowMapper;

    public DefaultWorkflowService(DefaultWorkflowStateRepository defaultWorkflowStateRepository,
                                  WorkflowMapper workflowMapper) {
        this.defaultWorkflowStateRepository = defaultWorkflowStateRepository;
        this.workflowMapper = workflowMapper;
    }

    @Transactional(readOnly = true)
    public DefaultWorkflowResponseDTO getDefaultWorkflow() {
        return workflowMapper.toDefaultDto(findStates());
    }

    @Transactional
    public DefaultWorkflowStateResponseDTO createState(DefaultWorkflowStateRequestDTO dto) {
        List<DefaultWorkflowState> states = findStates();

        DefaultWorkflowState state = new DefaultWorkflowState();
        state.setPosition(WorkflowRules.nextPosition(states));
        apply(dto, state, states);

        return workflowMapper.toDefaultStateDto(defaultWorkflowStateRepository.save(state));
    }

    @Transactional
    public DefaultWorkflowStateResponseDTO updateState(String stateUuid, DefaultWorkflowStateRequestDTO dto) {
        List<DefaultWorkflowState> states = findStates();
        DefaultWorkflowState state = WorkflowRules.findStateOrElseThrow(states, stateUuid);

        apply(dto, state, states);

        return workflowMapper.toDefaultStateDto(state);
    }

    @Transactional
    public void deleteState(String stateUuid) {
        List<DefaultWorkflowState> states = findStates();
        DefaultWorkflowState state = WorkflowRules.findStateOrElseThrow(states, stateUuid);

        WorkflowRules.detach(states, state);
        defaultWorkflowStateRepository.delete(state);
    }

    @Transactional
    public void reorderStates(WorkflowStateOrderRequestDTO dto) {
        WorkflowRules.reorder(findStates(), dto.getStateIds());
    }

    @Transactional
    public void updateTransitions(WorkflowTransitionsRequestDTO dto) {
        WorkflowRules.replaceTransitions(findStates(), dto.getTransitions());
    }

    private List<DefaultWorkflowState> findStates() {
        return defaultWorkflowStateRepository.findAllByOrderByPosition();
    }

    private void apply(DefaultWorkflowStateRequestDTO dto, DefaultWorkflowState state,
                       List<DefaultWorkflowState> states) {
        List<DefaultWorkflowStateTranslation> translations = dto.getTranslations().stream()
                .map(workflowMapper::toTranslation)
                .toList();
        translations.forEach(translation -> translation.setName(translation.getName().strip()));

        TranslationUtils.checkEveryLanguageOnce(
                translations.stream().map(DefaultWorkflowStateTranslation::getLanguage).toList(),
                InvalidWorkflowStateTranslationsException::duplicated,
                InvalidWorkflowStateTranslationsException::missing);
        translations.forEach(translation -> WorkflowRules.checkNameIsFree(states, state,
                other -> other.getName(translation.getLanguage()), translation.getName()));
        WorkflowRules.applyFlags(states, state, dto.getInitialState(), dto.getFinalState());

        state.getTranslations().clear();
        state.getTranslations().addAll(translations);
    }
}
