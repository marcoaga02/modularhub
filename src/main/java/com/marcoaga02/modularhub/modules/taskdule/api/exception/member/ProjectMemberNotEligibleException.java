package com.marcoaga02.modularhub.modules.taskdule.api.exception.member;

import com.marcoaga02.modularhub.core.api.exception.BadRequestException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.TaskduleExceptionCodes;

import java.util.Collection;
import java.util.Map;

public class ProjectMemberNotEligibleException extends BadRequestException {

    public ProjectMemberNotEligibleException(Collection<String> uuids) {
        super("At least one user is not active or cannot access Taskdule: " + uuids,
                TaskduleExceptionCodes.Model.ProjectMember.NOT_ELIGIBLE, Map.of());
    }
}
