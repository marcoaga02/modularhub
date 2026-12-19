package com.marcoaga02.modularhub.modules.taskdule.api.exception.workflow;

import com.marcoaga02.modularhub.core.api.exception.ConflictException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.TaskduleExceptionCodes;

import java.util.Map;

public class InitialStateException extends ConflictException {

    private InitialStateException(String message, String errorCode) {
        super(message, errorCode, Map.of());
    }

    public static InitialStateException notDeletable() {
        return new InitialStateException("The initial state cannot be deleted",
                TaskduleExceptionCodes.Model.WorkflowState.INITIAL_NOT_DELETABLE);
    }

    public static InitialStateException required() {
        return new InitialStateException("The workflow must keep an initial state",
                TaskduleExceptionCodes.Model.WorkflowState.INITIAL_REQUIRED);
    }
}
