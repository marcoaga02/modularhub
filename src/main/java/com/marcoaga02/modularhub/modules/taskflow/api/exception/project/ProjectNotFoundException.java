package com.marcoaga02.modularhub.modules.taskflow.api.exception.project;

import com.marcoaga02.modularhub.core.api.exception.NotFoundException;
import com.marcoaga02.modularhub.modules.taskflow.api.exception.TaskFlowExceptionCodes;

import java.util.Map;

public class ProjectNotFoundException extends NotFoundException {

    public ProjectNotFoundException(String uuid) {
        super("Project not found: " + uuid, TaskFlowExceptionCodes.Model.Project.NOT_FOUND, Map.of());
    }
}
