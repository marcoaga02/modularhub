package com.marcoaga02.modularhub.modules.taskdule.config;

import com.marcoaga02.modularhub.core.domain.model.Language;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.DefaultWorkflowState;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.DefaultWorkflowStateRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.DefaultApplicationArguments;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DefaultWorkflowInitializerTest {

    private static final DefaultApplicationArguments ARGS = new DefaultApplicationArguments();

    @Mock
    private DefaultWorkflowStateRepository defaultWorkflowStateRepository;

    @InjectMocks
    private DefaultWorkflowInitializer initializer;

    @Captor
    private ArgumentCaptor<List<DefaultWorkflowState>> savedStates;

    @Test
    void run_shouldCreateTheDefaultWorkflowFromDraftToDoneOrCanceled_whenNoDefaultStateExists() {
        when(defaultWorkflowStateRepository.count()).thenReturn(0L);

        initializer.run(ARGS);

        verify(defaultWorkflowStateRepository).saveAll(savedStates.capture());
        assertThat(savedStates.getValue())
                .extracting(state -> state.getName(Language.EN), state -> state.getName(Language.IT),
                        DefaultWorkflowState::getPosition, DefaultWorkflowState::isInitialState,
                        DefaultWorkflowState::isFinalState)
                .containsExactly(
                        tuple("Draft", "Bozza", 0, true, false),
                        tuple("To Do", "Da fare", 1, false, false),
                        tuple("In Progress", "In corso", 2, false, false),
                        tuple("Done", "Completato", 3, false, true),
                        tuple("Canceled", "Annullato", 4, false, true));
    }

    @Test
    void run_shouldAllowToCancelReopenAndStepBack_whenNoDefaultStateExists() {
        when(defaultWorkflowStateRepository.count()).thenReturn(0L);

        initializer.run(ARGS);

        verify(defaultWorkflowStateRepository).saveAll(savedStates.capture());
        List<DefaultWorkflowState> states = savedStates.getValue();
        DefaultWorkflowState draft = states.getFirst();
        DefaultWorkflowState todo = states.get(1);
        DefaultWorkflowState progress = states.get(2);
        DefaultWorkflowState done = states.get(3);
        DefaultWorkflowState canceled = states.getLast();
        assertThat(draft.getTargets()).containsExactlyInAnyOrder(todo, canceled);
        assertThat(todo.getTargets()).containsExactlyInAnyOrder(draft, progress, canceled);
        assertThat(progress.getTargets()).containsExactlyInAnyOrder(todo, done, canceled);
        assertThat(done.getTargets()).containsExactly(progress);
        assertThat(canceled.getTargets()).containsExactly(todo);
    }

    @Test
    void run_shouldKeepTheDefaultWorkflow_whenItAlreadyExists() {
        when(defaultWorkflowStateRepository.count()).thenReturn(3L);

        initializer.run(ARGS);

        verify(defaultWorkflowStateRepository, never()).saveAll(any());
    }
}
