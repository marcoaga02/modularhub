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
    @PreAuthorize("@workflowPermissions.canReadWorkflow()")
    public ResponseEntity<WorkflowResponseDTO> getWorkflow(String uuid) {
        return ResponseEntity.ok(workflowService.getWorkflow(uuid));
    }

    @Override
    @PreAuthorize("@workflowPermissions.canManageWorkflow()")
    public ResponseEntity<WorkflowStateResponseDTO> createWorkflowState(String uuid, WorkflowStateRequestDTO state) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(workflowService.createState(uuid, state));
    }

    @Override
    @PreAuthorize("@workflowPermissions.canManageWorkflow()")
    public ResponseEntity<WorkflowStateResponseDTO> updateWorkflowState(String uuid, String stateUuid,
                                                                        WorkflowStateRequestDTO state) {
        return ResponseEntity.ok(workflowService.updateState(uuid, stateUuid, state));
    }

    @Override
    @PreAuthorize("@workflowPermissions.canManageWorkflow()")
    public ResponseEntity<Void> deleteWorkflowState(String uuid, String stateUuid, String targetStateUuid) {
        workflowService.deleteState(uuid, stateUuid, targetStateUuid);

        return ResponseEntity.noContent().build();
    }

    @Override
    @PreAuthorize("@workflowPermissions.canManageWorkflow()")
    public ResponseEntity<Void> reorderWorkflowStates(String uuid, WorkflowStateOrderRequestDTO order) {
        workflowService.reorderStates(uuid, order);

        return ResponseEntity.noContent().build();
    }

    @Override
    @PreAuthorize("@workflowPermissions.canManageWorkflow()")
    public ResponseEntity<Void> updateWorkflowTransitions(String uuid, WorkflowTransitionsRequestDTO transitions) {
        workflowService.updateTransitions(uuid, transitions);

        return ResponseEntity.noContent().build();
    }

}
