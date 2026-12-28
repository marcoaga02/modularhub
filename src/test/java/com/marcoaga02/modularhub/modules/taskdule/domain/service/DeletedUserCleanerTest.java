package com.marcoaga02.modularhub.modules.taskdule.domain.service;

import com.marcoaga02.modularhub.core.domain.event.UserDeletedEvent;
import com.marcoaga02.modularhub.core.domain.model.Language;
import com.marcoaga02.modularhub.core.domain.model.User;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.ProjectMemberRepository;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.TaskRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static com.marcoaga02.modularhub.fixture.UserFixtures.user;
import static org.mockito.Mockito.inOrder;

@ExtendWith(MockitoExtension.class)
class DeletedUserCleanerTest {

    @Mock
    private TaskRepository taskRepository;

    @Mock
    private ProjectMemberRepository projectMemberRepository;

    @InjectMocks
    private DeletedUserCleaner deletedUserCleaner;

    @Test
    void onUserDeleted_shouldUnassignTheTasksOfTheUserAndThenDeleteTheMemberships() {
        User mario = user("mario", Language.IT);

        deletedUserCleaner.onUserDeleted(new UserDeletedEvent(mario));

        InOrder inOrder = inOrder(taskRepository, projectMemberRepository);
        inOrder.verify(taskRepository).unassignFromAllProjects(mario);
        inOrder.verify(projectMemberRepository).deleteByUser(mario);
    }
}
