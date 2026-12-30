package com.marcoaga02.modularhub.modules.taskdule.api.exception.project;

import com.marcoaga02.modularhub.core.api.exception.ForbiddenException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.TaskduleExceptionCodes;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.ProjectPermission;

import java.util.Map;

public class ProjectPermissionRequiredException extends ForbiddenException {

    public ProjectPermissionRequiredException(String uuid, ProjectPermission permission) {
        super("The operation requires the permission " + permission + " in the project: " + uuid,
                TaskduleExceptionCodes.Model.Project.PERMISSION_REQUIRED, Map.of());
    }
}
