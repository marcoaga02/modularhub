package com.marcoaga02.modularhub.modules.taskdule.api.exception.workflow;

import com.marcoaga02.modularhub.core.api.exception.BadRequestException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.TaskduleExceptionCodes;

import java.util.Map;

public class InitialFinalStateException extends BadRequestException {

    public InitialFinalStateException() {
        super("The initial state cannot be final", TaskduleExceptionCodes.Model.WorkflowState.INITIAL_AND_FINAL, Map.of());
    }
}
