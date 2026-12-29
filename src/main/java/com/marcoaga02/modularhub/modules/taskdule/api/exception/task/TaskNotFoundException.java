package com.marcoaga02.modularhub.modules.taskdule.api.exception.task;

import com.marcoaga02.modularhub.core.api.exception.NotFoundException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.TaskduleExceptionCodes;

import java.util.Map;

public class TaskNotFoundException extends NotFoundException {

    public TaskNotFoundException(String uuid) {
        super("Task not found: " + uuid, TaskduleExceptionCodes.Model.Task.NOT_FOUND, Map.of());
    }
}
