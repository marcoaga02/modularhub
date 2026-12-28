package com.marcoaga02.modularhub.modules.taskdule.api.exception.task;

import com.marcoaga02.modularhub.core.api.exception.BadRequestException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.TaskduleExceptionCodes;

import java.util.Map;

public class TaskAssigneeNotMemberException extends BadRequestException {

    public TaskAssigneeNotMemberException(String uuid) {
        super("The assignee is not a member of the project, user: " + uuid,
                TaskduleExceptionCodes.Model.Task.ASSIGNEE_NOT_MEMBER, Map.of());
    }
}
