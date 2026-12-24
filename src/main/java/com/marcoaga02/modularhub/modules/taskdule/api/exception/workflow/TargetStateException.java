package com.marcoaga02.modularhub.modules.taskdule.api.exception.workflow;

import com.marcoaga02.modularhub.core.api.exception.BadRequestException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.TaskduleExceptionCodes;

import java.util.Map;

public class TargetStateException extends BadRequestException {

    private TargetStateException(String message, String errorCode) {
        super(message, errorCode, Map.of());
    }

    public static TargetStateException required() {
        return new TargetStateException("The state has tasks: a target state is required",
                TaskduleExceptionCodes.Model.WorkflowState.TARGET_REQUIRED);
    }

    public static TargetStateException invalid() {
        return new TargetStateException("The target state must be another state of the project",
                TaskduleExceptionCodes.Model.WorkflowState.TARGET_INVALID);
    }
}
