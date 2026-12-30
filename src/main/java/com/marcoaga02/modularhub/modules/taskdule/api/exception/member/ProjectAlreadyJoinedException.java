package com.marcoaga02.modularhub.modules.taskdule.api.exception.member;

import com.marcoaga02.modularhub.core.api.exception.ConflictException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.TaskduleExceptionCodes;

import java.util.Map;

public class ProjectAlreadyJoinedException extends ConflictException {

    public ProjectAlreadyJoinedException(String uuid) {
        super("Current user is already a member of the project: " + uuid,
                TaskduleExceptionCodes.Model.ProjectMember.ALREADY_JOINED, Map.of());
    }
}
