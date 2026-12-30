package com.marcoaga02.modularhub.modules.taskdule.api.exception.role;

import com.marcoaga02.modularhub.core.api.exception.ConflictException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.TaskduleExceptionCodes;

import java.util.Map;

public class ProjectRoleInUseException extends ConflictException {

    public ProjectRoleInUseException(String uuid, long memberCount) {
        super("Project role is assigned to " + memberCount + " members: " + uuid,
                TaskduleExceptionCodes.Model.ProjectRole.IN_USE, Map.of("count", memberCount));
    }
}
