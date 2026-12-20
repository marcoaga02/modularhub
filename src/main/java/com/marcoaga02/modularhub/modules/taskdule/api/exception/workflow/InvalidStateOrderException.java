package com.marcoaga02.modularhub.modules.taskdule.api.exception.workflow;

import com.marcoaga02.modularhub.core.api.exception.BadRequestException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.TaskduleExceptionCodes;

import java.util.Map;

public class InvalidStateOrderException extends BadRequestException {

    public InvalidStateOrderException() {
        super("The order does not contain exactly the workflow states",
                TaskduleExceptionCodes.Model.WorkflowState.INVALID_ORDER, Map.of());
    }
}
