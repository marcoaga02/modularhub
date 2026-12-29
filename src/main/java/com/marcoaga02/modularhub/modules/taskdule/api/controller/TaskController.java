package com.marcoaga02.modularhub.modules.taskdule.api.controller;

import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskAssigneeUpdateRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskCreateRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskCriteriaDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskDescriptionUpdateRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskDetailResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskListResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskNameUpdateRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskPositionUpdateRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskPriorityDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskPriorityUpdateRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskStateUpdateRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.openapi.TaskApi;
import com.marcoaga02.modularhub.modules.taskdule.domain.service.TaskService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class TaskController implements TaskApi {

    private final TaskService taskService;

    public TaskController(TaskService taskService) {
        this.taskService = taskService;
    }

    @Override
    @PreAuthorize("@projectPermissions.canAccessProjects()")
    public ResponseEntity<TaskListResponseDTO> getProjectTasks(String projectUuid, List<String> state,
                                                               List<TaskPriorityDTO> priority, String text,
                                                               List<String> assignee, Boolean unassigned) {
        TaskCriteriaDTO criteria = new TaskCriteriaDTO(state, priority, text, assignee, unassigned);

        return ResponseEntity.ok(taskService.getTasks(projectUuid, criteria));
    }

    @Override
    @PreAuthorize("@projectPermissions.canAccessProjects()")
    public ResponseEntity<TaskResponseDTO> createTask(String projectUuid, TaskCreateRequestDTO task) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(taskService.createTask(projectUuid, task));
    }

    @Override
    @PreAuthorize("@projectPermissions.canAccessProjects()")
    public ResponseEntity<TaskDetailResponseDTO> getTask(String projectUuid, String taskUuid) {
        return ResponseEntity.ok(taskService.getTask(projectUuid, taskUuid));
    }

    @Override
    @PreAuthorize("@projectPermissions.canAccessProjects()")
    public ResponseEntity<TaskDetailResponseDTO> updateTaskName(String projectUuid, String taskUuid,
                                                                TaskNameUpdateRequestDTO request) {
        return ResponseEntity.ok(taskService.updateName(projectUuid, taskUuid, request));
    }

    @Override
    @PreAuthorize("@projectPermissions.canAccessProjects()")
    public ResponseEntity<TaskDetailResponseDTO> updateTaskDescription(String projectUuid, String taskUuid,
                                                                       TaskDescriptionUpdateRequestDTO request) {
        return ResponseEntity.ok(taskService.updateDescription(projectUuid, taskUuid, request));
    }

    @Override
    @PreAuthorize("@projectPermissions.canAccessProjects()")
    public ResponseEntity<TaskDetailResponseDTO> updateTaskPriority(String projectUuid, String taskUuid,
                                                                    TaskPriorityUpdateRequestDTO request) {
        return ResponseEntity.ok(taskService.updatePriority(projectUuid, taskUuid, request));
    }

    @Override
    @PreAuthorize("@projectPermissions.canAccessProjects()")
    public ResponseEntity<TaskDetailResponseDTO> updateTaskState(String projectUuid, String taskUuid,
                                                                 TaskStateUpdateRequestDTO request) {
        return ResponseEntity.ok(taskService.updateState(projectUuid, taskUuid, request));
    }

    @Override
    @PreAuthorize("@projectPermissions.canAccessProjects()")
    public ResponseEntity<TaskDetailResponseDTO> updateTaskAssignee(String projectUuid, String taskUuid,
                                                                    TaskAssigneeUpdateRequestDTO request) {
        return ResponseEntity.ok(taskService.updateAssignee(projectUuid, taskUuid, request));
    }

    @Override
    @PreAuthorize("@projectPermissions.canAccessProjects()")
    public ResponseEntity<Void> updateTaskPosition(String projectUuid, String taskUuid,
                                                   TaskPositionUpdateRequestDTO request) {
        taskService.updatePosition(projectUuid, taskUuid, request);
        return ResponseEntity.noContent().build();
    }

    @Override
    @PreAuthorize("@projectPermissions.canAccessProjects()")
    public ResponseEntity<Void> deleteTask(String projectUuid, String taskUuid) {
        taskService.deleteTask(projectUuid, taskUuid);
        return ResponseEntity.noContent().build();
    }

}
