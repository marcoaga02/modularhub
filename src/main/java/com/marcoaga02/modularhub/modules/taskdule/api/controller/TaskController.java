package com.marcoaga02.modularhub.modules.taskdule.api.controller;

import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskCreateRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskCriteriaDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskListResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskPriorityDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskResponseDTO;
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
    public ResponseEntity<TaskListResponseDTO> getProjectTasks(String uuid, List<String> state,
                                                               List<TaskPriorityDTO> priority, String text,
                                                               List<String> assignee, Boolean unassigned) {
        TaskCriteriaDTO criteria = new TaskCriteriaDTO(state, priority, text, assignee, unassigned);

        return ResponseEntity.ok(taskService.getTasks(uuid, criteria));
    }

    @Override
    @PreAuthorize("@projectPermissions.canAccessProjects()")
    public ResponseEntity<TaskResponseDTO> createTask(String uuid, TaskCreateRequestDTO task) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(taskService.createTask(uuid, task));
    }

}
