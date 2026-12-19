package com.marcoaga02.modularhub.modules.taskdule.api.exception.workflow;

import com.marcoaga02.modularhub.core.api.exception.NotFoundException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.TaskduleExceptionCodes;

import java.util.Map;

public class WorkflowStateNotFoundException extends NotFoundException {

    public WorkflowStateNotFoundException(String uuid) {
        super("Workflow state not found: " + uuid, TaskduleExceptionCodes.Model.WorkflowState.NOT_FOUND, Map.of());
    }
}
