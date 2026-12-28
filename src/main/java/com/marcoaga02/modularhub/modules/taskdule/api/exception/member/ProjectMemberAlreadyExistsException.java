package com.marcoaga02.modularhub.modules.taskdule.api.exception.member;

import com.marcoaga02.modularhub.core.api.exception.ConflictException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.TaskduleExceptionCodes;

import java.util.Collection;
import java.util.Map;

public class ProjectMemberAlreadyExistsException extends ConflictException {

    public ProjectMemberAlreadyExistsException(Collection<String> uuids) {
        super("At least one user is already a member of the project: " + uuids,
                TaskduleExceptionCodes.Model.ProjectMember.ALREADY_EXISTS, Map.of());
    }
}
