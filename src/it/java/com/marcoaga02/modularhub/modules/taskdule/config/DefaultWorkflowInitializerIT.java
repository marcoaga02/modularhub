package com.marcoaga02.modularhub.modules.taskdule.config;

import com.marcoaga02.modularhub.config.BaseITWithMockIdentity;
import com.marcoaga02.modularhub.core.domain.model.Language;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.DefaultWorkflowState;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.DefaultWorkflowStateRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

@Transactional
class DefaultWorkflowInitializerIT extends BaseITWithMockIdentity {

    @Autowired
    private DefaultWorkflowInitializer defaultWorkflowInitializer;

    @Autowired
    private DefaultWorkflowStateRepository defaultWorkflowStateRepository;

    @Test
    void run_shouldHaveCreatedTheDefaultWorkflowOnlyOnce_whenStartedAgain() {
        defaultWorkflowInitializer.run(new DefaultApplicationArguments());

        assertThat(defaultWorkflowStateRepository.findAllByOrderByPosition())
                .extracting(state -> state.getName(Language.EN), DefaultWorkflowState::getPosition,
                        state -> state.getTargets().size())
                .containsExactly(
                        tuple("To Do", 0, 1),
                        tuple("In Progress", 1, 2),
                        tuple("Done", 2, 1));
    }
}
