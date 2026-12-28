package com.marcoaga02.modularhub.modules.taskdule.domain.service;

import com.marcoaga02.modularhub.core.domain.event.UserDeletedEvent;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.ProjectMemberRepository;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.TaskRepository;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class DeletedUserCleaner {

    private final TaskRepository taskRepository;

    private final ProjectMemberRepository projectMemberRepository;

    public DeletedUserCleaner(TaskRepository taskRepository, ProjectMemberRepository projectMemberRepository) {
        this.taskRepository = taskRepository;
        this.projectMemberRepository = projectMemberRepository;
    }

    @EventListener
    @Transactional
    public void onUserDeleted(UserDeletedEvent event) {
        taskRepository.unassignFromAllProjects(event.user());
        projectMemberRepository.deleteByUser(event.user());
    }
}
