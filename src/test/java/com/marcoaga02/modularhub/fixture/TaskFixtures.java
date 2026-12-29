package com.marcoaga02.modularhub.fixture;

import com.marcoaga02.modularhub.core.domain.model.User;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.Project;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.Task;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.TaskPriority;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.WorkflowState;

import java.time.OffsetDateTime;

public final class TaskFixtures {

    private TaskFixtures() {
    }

    public static Task task(WorkflowState state, int number, String rank) {
        Project project = state.getProject();
        Task task = new Task();
        task.setProject(project);
        task.setNumber(number);
        task.setName("task-" + project.getCode() + "-" + number);
        task.setPriority(TaskPriority.MEDIUM);
        task.setState(state);
        task.setRank(rank);
        return task;
    }

    public static Task task(WorkflowState state, int number, String name, TaskPriority priority) {
        Task task = task(state, number, "%06d".formatted(number));
        task.setName(name);
        task.setPriority(priority);
        return task;
    }

    public static Task deleted(Task task) {
        task.setDeletedOn(OffsetDateTime.now());
        return task;
    }

    public static Task assigned(Task task, User assignee) {
        task.setAssignee(assignee);
        return task;
    }
}
