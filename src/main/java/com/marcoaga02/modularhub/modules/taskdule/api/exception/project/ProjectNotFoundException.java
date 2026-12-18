package com.marcoaga02.modularhub.modules.taskdule.api.exception.project;

import com.marcoaga02.modularhub.core.api.exception.NotFoundException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.TaskduleExceptionCodes;

import java.util.Map;

public class ProjectNotFoundException extends NotFoundException {

    public ProjectNotFoundException(String uuid) {
        super("Project not found: " + uuid, TaskduleExceptionCodes.Model.Project.NOT_FOUND, Map.of());
    }
}
