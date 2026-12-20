package com.marcoaga02.modularhub.modules.taskdule.api.controller;

import com.marcoaga02.modularhub.modules.taskdule.api.dto.DefaultWorkflowResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.DefaultWorkflowStateRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.DefaultWorkflowStateResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.WorkflowStateOrderRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.WorkflowTransitionsRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.openapi.DefaultWorkflowApi;
import com.marcoaga02.modularhub.modules.taskdule.domain.service.DefaultWorkflowService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class DefaultWorkflowController implements DefaultWorkflowApi {

    private final DefaultWorkflowService defaultWorkflowService;

    public DefaultWorkflowController(DefaultWorkflowService defaultWorkflowService) {
        this.defaultWorkflowService = defaultWorkflowService;
    }

    @Override
    @PreAuthorize("@defaultWorkflowPermissions.canReadDefaultWorkflow()")
    public ResponseEntity<DefaultWorkflowResponseDTO> getDefaultWorkflow() {
        return ResponseEntity.ok(defaultWorkflowService.getDefaultWorkflow());
    }

    @Override
    @PreAuthorize("@defaultWorkflowPermissions.canManageDefaultWorkflow()")
    public ResponseEntity<DefaultWorkflowStateResponseDTO> createDefaultWorkflowState(
            DefaultWorkflowStateRequestDTO state) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(defaultWorkflowService.createState(state));
    }

    @Override
    @PreAuthorize("@defaultWorkflowPermissions.canManageDefaultWorkflow()")
    public ResponseEntity<DefaultWorkflowStateResponseDTO> updateDefaultWorkflowState(
            String stateUuid, DefaultWorkflowStateRequestDTO state) {
        return ResponseEntity.ok(defaultWorkflowService.updateState(stateUuid, state));
    }

    @Override
    @PreAuthorize("@defaultWorkflowPermissions.canManageDefaultWorkflow()")
    public ResponseEntity<Void> deleteDefaultWorkflowState(String stateUuid) {
        defaultWorkflowService.deleteState(stateUuid);

        return ResponseEntity.noContent().build();
    }

    @Override
    @PreAuthorize("@defaultWorkflowPermissions.canManageDefaultWorkflow()")
    public ResponseEntity<Void> reorderDefaultWorkflowStates(WorkflowStateOrderRequestDTO order) {
        defaultWorkflowService.reorderStates(order);

        return ResponseEntity.noContent().build();
    }

    @Override
    @PreAuthorize("@defaultWorkflowPermissions.canManageDefaultWorkflow()")
    public ResponseEntity<Void> updateDefaultWorkflowTransitions(WorkflowTransitionsRequestDTO transitions) {
        defaultWorkflowService.updateTransitions(transitions);

        return ResponseEntity.noContent().build();
    }

}
