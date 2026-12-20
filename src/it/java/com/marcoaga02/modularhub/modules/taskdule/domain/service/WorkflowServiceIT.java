package com.marcoaga02.modularhub.modules.taskdule.domain.service;

import com.marcoaga02.modularhub.config.BaseITWithMockIdentity;
import com.marcoaga02.modularhub.core.domain.model.Language;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.Project;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.WorkflowState;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.ProjectRepository;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.WorkflowStateRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static com.marcoaga02.modularhub.fixture.ProjectFixtures.project;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

@Transactional
class WorkflowServiceIT extends BaseITWithMockIdentity {

    @Autowired
    private WorkflowService workflowService;

    @Autowired
    private ProjectRepository projectRepository;

    @Autowired
    private WorkflowStateRepository workflowStateRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void copyDefaultWorkflow_shouldPersistTheStatesWithTheirTransitionsInTheGivenLanguage() {
        Project project = projectRepository.save(project("ALPHA"));

        workflowService.copyDefaultWorkflow(project, Language.IT);
        entityManager.flush();
        entityManager.clear();

        List<WorkflowState> states = workflowStateRepository.findAll().stream()
                .filter(state -> state.getProject().getId().equals(project.getId()))
                .toList();
        assertThat(states)
                .extracting(WorkflowState::getName, WorkflowState::isInitialState, WorkflowState::isFinalState,
                        state -> state.getTargets().stream().map(WorkflowState::getName).sorted().toList())
                .containsExactlyInAnyOrder(
                        tuple("Bozza", true, false, List.of("Annullato", "Da fare")),
                        tuple("Da fare", false, false, List.of("Annullato", "Bozza", "In corso")),
                        tuple("In corso", false, false, List.of("Annullato", "Completato", "Da fare")),
                        tuple("Completato", false, true, List.of("In corso")),
                        tuple("Annullato", false, true, List.of("Da fare")));
    }
}
