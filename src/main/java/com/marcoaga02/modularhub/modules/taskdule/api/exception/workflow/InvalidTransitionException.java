package com.marcoaga02.modularhub.modules.taskdule.api.exception.workflow;

import com.marcoaga02.modularhub.core.api.exception.BadRequestException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.TaskduleExceptionCodes;

import java.util.Map;

public class InvalidTransitionException extends BadRequestException {

    private InvalidTransitionException(String message, String errorCode) {
        super(message, errorCode, Map.of());
    }

    public static InvalidTransitionException selfLoop() {
        return new InvalidTransitionException("Transition to the same state",
                TaskduleExceptionCodes.Model.WorkflowTransition.SELF_LOOP);
    }

    public static InvalidTransitionException duplicate() {
        return new InvalidTransitionException("Duplicated transition",
                TaskduleExceptionCodes.Model.WorkflowTransition.DUPLICATE);
    }

    public static InvalidTransitionException unknownState() {
        return new InvalidTransitionException("Transition between states outside the workflow",
                TaskduleExceptionCodes.Model.WorkflowTransition.UNKNOWN_STATE);
    }
}
