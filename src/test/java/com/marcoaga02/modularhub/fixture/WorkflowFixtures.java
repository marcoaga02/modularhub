package com.marcoaga02.modularhub.fixture;

import com.marcoaga02.modularhub.core.domain.model.Language;
import com.marcoaga02.modularhub.modules.taskflow.domain.model.DefaultWorkflowState;
import com.marcoaga02.modularhub.modules.taskflow.domain.model.DefaultWorkflowStateTranslation;

import java.util.HashSet;
import java.util.Set;

public final class WorkflowFixtures {

    private WorkflowFixtures() {
    }

    public static DefaultWorkflowState defaultState(int position, String englishName, String italianName) {
        DefaultWorkflowState state = new DefaultWorkflowState();
        state.setPosition(position);
        state.setTranslations(new HashSet<>(Set.of(
                new DefaultWorkflowStateTranslation(Language.EN, englishName),
                new DefaultWorkflowStateTranslation(Language.IT, italianName))));
        return state;
    }
}
