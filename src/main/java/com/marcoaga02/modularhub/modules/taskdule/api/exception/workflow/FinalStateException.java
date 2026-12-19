package com.marcoaga02.modularhub.modules.taskdule.api.exception.workflow;

import com.marcoaga02.modularhub.core.api.exception.ConflictException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.TaskduleExceptionCodes;

import java.util.Map;

public class FinalStateException extends ConflictException {

    public FinalStateException() {
        super("The workflow must keep at least one final state", TaskduleExceptionCodes.Model.WorkflowState.LAST_FINAL,
                Map.of());
    }
}
