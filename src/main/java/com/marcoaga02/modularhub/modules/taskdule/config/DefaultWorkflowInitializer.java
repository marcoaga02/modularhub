package com.marcoaga02.modularhub.modules.taskdule.config;

import com.marcoaga02.modularhub.core.domain.model.Language;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.DefaultWorkflowState;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.DefaultWorkflowStateTranslation;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.DefaultWorkflowStateRepository;
import com.marcoaga02.modularhub.modules.taskdule.util.constant.DefaultWorkflowConstants;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

@Slf4j
@Component
public class DefaultWorkflowInitializer implements ApplicationRunner {

    private final DefaultWorkflowStateRepository defaultWorkflowStateRepository;

    public DefaultWorkflowInitializer(DefaultWorkflowStateRepository defaultWorkflowStateRepository) {
        this.defaultWorkflowStateRepository = defaultWorkflowStateRepository;
    }

    @Override
    @Transactional
    public void run(@NonNull ApplicationArguments args) {
        if (defaultWorkflowStateRepository.count() > 0) {
            return;
        }

        defaultWorkflowStateRepository.saveAll(defaultStates());
        log.info("Default workflow initialized");
    }

    private static List<DefaultWorkflowState> defaultStates() {
        List<Map<Language, String>> names = DefaultWorkflowConstants.STATE_NAMES;
        List<DefaultWorkflowState> states = IntStream.range(0, names.size())
                .mapToObj(position -> state(names.get(position), position))
                .toList();

        states.get(DefaultWorkflowConstants.INITIAL_STATE).setInitialState(true);
        DefaultWorkflowConstants.FINAL_STATES.forEach(position -> states.get(position).setFinalState(true));
        DefaultWorkflowConstants.TRANSITIONS.forEach((from, targets) -> targets
                .forEach(to -> states.get(from).getTargets().add(states.get(to))));

        return states;
    }

    private static DefaultWorkflowState state(Map<Language, String> names, int position) {
        DefaultWorkflowState state = new DefaultWorkflowState();
        state.setPosition(position);
        state.setTranslations(names.entrySet().stream()
                .map(entry -> new DefaultWorkflowStateTranslation(entry.getKey(), entry.getValue()))
                .collect(Collectors.toSet()));
        return state;
    }
}
