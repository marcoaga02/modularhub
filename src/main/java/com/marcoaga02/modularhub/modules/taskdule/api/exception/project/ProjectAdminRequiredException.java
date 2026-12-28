package com.marcoaga02.modularhub.modules.taskdule.api.exception.project;

import com.marcoaga02.modularhub.core.api.exception.ForbiddenException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.TaskduleExceptionCodes;

import java.util.Map;

public class ProjectAdminRequiredException extends ForbiddenException {

    public ProjectAdminRequiredException(String uuid) {
        super("The operation requires the admin role in the project: " + uuid,
                TaskduleExceptionCodes.Model.Project.ADMIN_REQUIRED, Map.of());
    }
}
