package com.marcoaga02.modularhub.modules.taskdule.api.exception.task;

import com.marcoaga02.modularhub.core.api.exception.ForbiddenException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.TaskduleExceptionCodes;

import java.util.Map;

public class TaskDeletionForbiddenException extends ForbiddenException {

    public TaskDeletionForbiddenException(String uuid) {
        super("Only the author or a project admin can delete the task: " + uuid,
                TaskduleExceptionCodes.Model.Task.DELETION_FORBIDDEN, Map.of());
    }
}
