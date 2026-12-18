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
    void run_shouldCreateTheDefaultWorkflowFromToDoToDone_whenNoDefaultStateExists() {
        when(defaultWorkflowStateRepository.count()).thenReturn(0L);

        initializer.run(ARGS);

        verify(defaultWorkflowStateRepository).saveAll(savedStates.capture());
        assertThat(savedStates.getValue())
                .extracting(state -> state.getName(Language.EN), state -> state.getName(Language.IT),
                        DefaultWorkflowState::getPosition, DefaultWorkflowState::isInitialState,
                        DefaultWorkflowState::isFinalState)
                .containsExactly(
                        tuple("To Do", "Da fare", 0, true, false),
                        tuple("In Progress", "In corso", 1, false, false),
                        tuple("Done", "Completato", 2, false, true));
    }

    @Test
    void run_shouldConnectAdjacentDefaultStatesInBothDirections_whenNoDefaultStateExists() {
        when(defaultWorkflowStateRepository.count()).thenReturn(0L);

        initializer.run(ARGS);

        verify(defaultWorkflowStateRepository).saveAll(savedStates.capture());
        List<DefaultWorkflowState> states = savedStates.getValue();
        DefaultWorkflowState todo = states.getFirst();
        DefaultWorkflowState progress = states.get(1);
        DefaultWorkflowState done = states.getLast();
        assertThat(todo.getTargets()).containsExactly(progress);
        assertThat(progress.getTargets()).containsExactlyInAnyOrder(todo, done);
        assertThat(done.getTargets()).containsExactly(progress);
    }

    @Test
    void run_shouldKeepTheDefaultWorkflow_whenItAlreadyExists() {
        when(defaultWorkflowStateRepository.count()).thenReturn(3L);

        initializer.run(ARGS);

        verify(defaultWorkflowStateRepository, never()).saveAll(any());
    }
}
