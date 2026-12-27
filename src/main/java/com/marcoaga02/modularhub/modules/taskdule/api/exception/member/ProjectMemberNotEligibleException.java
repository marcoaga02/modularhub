package com.marcoaga02.modularhub.modules.taskdule.api.exception.member;

import com.marcoaga02.modularhub.core.api.exception.BadRequestException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.TaskduleExceptionCodes;

import java.util.Map;

public class ProjectMemberNotEligibleException extends BadRequestException {

    public ProjectMemberNotEligibleException(String uuid) {
        super("The user is not active or cannot access Taskdule: " + uuid,
                TaskduleExceptionCodes.Model.ProjectMember.NOT_ELIGIBLE, Map.of());
    }
}
