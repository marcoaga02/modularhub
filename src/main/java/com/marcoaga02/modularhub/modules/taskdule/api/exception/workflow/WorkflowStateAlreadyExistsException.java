package com.marcoaga02.modularhub.modules.taskdule.api.exception.workflow;

import com.marcoaga02.modularhub.core.api.exception.ConflictException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.TaskduleExceptionCodes;

import java.util.Map;

public class WorkflowStateAlreadyExistsException extends ConflictException {

    public WorkflowStateAlreadyExistsException(String name) {
        super("Workflow state with the same name already exists", TaskduleExceptionCodes.Model.WorkflowState.ALREADY_EXISTS,
                Map.of("value", name));
    }
}
