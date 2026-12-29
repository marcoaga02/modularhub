package com.marcoaga02.modularhub.modules.taskdule.api.exception.task;

import com.marcoaga02.modularhub.core.api.exception.ConflictException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.TaskduleExceptionCodes;

import java.util.Map;

public class TaskTransitionNotAllowedException extends ConflictException {

    public TaskTransitionNotAllowedException(String fromUuid, String toUuid) {
        super("The workflow has no transition from state " + fromUuid + " to state " + toUuid,
                TaskduleExceptionCodes.Model.Task.TRANSITION_NOT_ALLOWED, Map.of());
    }
}
