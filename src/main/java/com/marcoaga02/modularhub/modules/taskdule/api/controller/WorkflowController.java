package com.marcoaga02.modularhub.modules.taskdule.api.controller;

import com.marcoaga02.modularhub.modules.taskdule.api.dto.WorkflowResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.WorkflowStateOrderRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.WorkflowStateRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.WorkflowStateResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.WorkflowTransitionsRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.openapi.WorkflowApi;
import com.marcoaga02.modularhub.modules.taskdule.domain.service.WorkflowService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class WorkflowController implements WorkflowApi {

    private final WorkflowService workflowService;

    public WorkflowController(WorkflowService workflowService) {
        this.workflowService = workflowService;
    }

    @Override
    @PreAuthorize("@projectPermissions.canAccessProjects()")
    public ResponseEntity<WorkflowResponseDTO> getWorkflow(String projectUuid) {
        return ResponseEntity.ok(workflowService.getWorkflow(projectUuid));
    }

    @Override
    @PreAuthorize("@projectPermissions.canAccessProjects()")
    public ResponseEntity<WorkflowStateResponseDTO> createWorkflowState(String projectUuid,
                                                                        WorkflowStateRequestDTO state) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(workflowService.createState(projectUuid, state));
    }

    @Override
    @PreAuthorize("@projectPermissions.canAccessProjects()")
    public ResponseEntity<WorkflowStateResponseDTO> updateWorkflowState(String projectUuid, String stateUuid,
                                                                        WorkflowStateRequestDTO state) {
        return ResponseEntity.ok(workflowService.updateState(projectUuid, stateUuid, state));
    }

    @Override
    @PreAuthorize("@projectPermissions.canAccessProjects()")
    public ResponseEntity<Void> deleteWorkflowState(String projectUuid, String stateUuid, String targetStateUuid) {
        workflowService.deleteState(projectUuid, stateUuid, targetStateUuid);

        return ResponseEntity.noContent().build();
    }

    @Override
    @PreAuthorize("@projectPermissions.canAccessProjects()")
    public ResponseEntity<Void> reorderWorkflowStates(String projectUuid, WorkflowStateOrderRequestDTO order) {
        workflowService.reorderStates(projectUuid, order);

        return ResponseEntity.noContent().build();
    }

    @Override
    @PreAuthorize("@projectPermissions.canAccessProjects()")
    public ResponseEntity<Void> updateWorkflowTransitions(String projectUuid,
                                                          WorkflowTransitionsRequestDTO transitions) {
        workflowService.updateTransitions(projectUuid, transitions);

        return ResponseEntity.noContent().build();
    }

}
