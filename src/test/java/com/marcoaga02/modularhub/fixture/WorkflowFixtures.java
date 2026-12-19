package com.marcoaga02.modularhub.fixture;

import com.marcoaga02.modularhub.core.domain.model.Language;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.DefaultWorkflowState;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.DefaultWorkflowStateTranslation;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.Project;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.WorkflowState;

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

    public static WorkflowState state(Project project, String name, int position) {
        WorkflowState state = new WorkflowState();
        state.setProject(project);
        state.setName(name);
        state.setPosition(position);
        return state;
    }
}
