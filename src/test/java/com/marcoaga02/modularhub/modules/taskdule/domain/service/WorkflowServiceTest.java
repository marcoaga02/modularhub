package com.marcoaga02.modularhub.modules.taskdule.domain.service;

import com.marcoaga02.modularhub.core.domain.model.Language;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.DefaultWorkflowState;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.Project;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.WorkflowState;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.DefaultWorkflowStateRepository;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.WorkflowStateRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collection;
import java.util.List;

import static com.marcoaga02.modularhub.fixture.ProjectFixtures.project;
import static com.marcoaga02.modularhub.fixture.WorkflowFixtures.defaultState;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WorkflowServiceTest {

    @Mock
    private DefaultWorkflowStateRepository defaultWorkflowStateRepository;

    @Mock
    private WorkflowStateRepository workflowStateRepository;

    @InjectMocks
    private WorkflowService workflowService;

    @Captor
    private ArgumentCaptor<Collection<WorkflowState>> savedStates;

    private Project project;

    @BeforeEach
    void setUp() {
        project = project("ALPHA");
    }

    @Nested
    class CopyDefaultWorkflow {

        @Test
        void copyDefaultWorkflow_shouldSaveACopyOfEveryDefaultStateInTheGivenLanguageForTheProject() {
            DefaultWorkflowState todo = defaultState(0, "To Do", "Da fare");
            todo.setInitialState(true);
            DefaultWorkflowState done = defaultState(1, "Done", "Fatto");
            done.setFinalState(true);
            when(defaultWorkflowStateRepository.findAll()).thenReturn(List.of(todo, done));

            workflowService.copyDefaultWorkflow(project, Language.IT);

            verify(workflowStateRepository).saveAll(savedStates.capture());
            assertThat(savedStates.getValue())
                    .extracting(WorkflowState::getProject, WorkflowState::getName, WorkflowState::getPosition,
                            WorkflowState::isInitialState, WorkflowState::isFinalState)
                    .containsExactlyInAnyOrder(
                            tuple(project, "Da fare", 0, true, false),
                            tuple(project, "Fatto", 1, false, true));
        }

        @Test
        void copyDefaultWorkflow_shouldPointTheTransitionsOfTheCopiesToTheCopiedStates() {
            DefaultWorkflowState todo = defaultState(0, "To Do", "Da fare");
            DefaultWorkflowState progress = defaultState(1, "In Progress", "In corso");
            DefaultWorkflowState done = defaultState(2, "Done", "Fatto");
            todo.getTargets().addAll(List.of(progress, done));
            progress.getTargets().add(done);
            when(defaultWorkflowStateRepository.findAll()).thenReturn(List.of(todo, progress, done));

            workflowService.copyDefaultWorkflow(project, Language.EN);

            verify(workflowStateRepository).saveAll(savedStates.capture());
            Collection<WorkflowState> copies = savedStates.getValue();
            assertThat(copyNamed(copies, "To Do").getTargets())
                    .containsExactlyInAnyOrder(copyNamed(copies, "In Progress"), copyNamed(copies, "Done"));
            assertThat(copyNamed(copies, "In Progress").getTargets()).containsExactly(copyNamed(copies, "Done"));
            assertThat(copyNamed(copies, "Done").getTargets()).isEmpty();
        }
    }

    private static WorkflowState copyNamed(Collection<WorkflowState> copies, String name) {
        return copies.stream()
                .filter(copy -> copy.getName().equals(name))
                .findFirst()
                .orElseThrow();
    }
}
