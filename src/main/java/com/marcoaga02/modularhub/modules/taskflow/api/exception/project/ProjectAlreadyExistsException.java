package com.marcoaga02.modularhub.modules.taskflow.api.exception.project;

import com.marcoaga02.modularhub.core.api.exception.ConflictException;
import com.marcoaga02.modularhub.modules.taskflow.api.exception.TaskFlowExceptionCodes;

import java.util.Map;

public class ProjectAlreadyExistsException extends ConflictException {

    private ProjectAlreadyExistsException(String field, String value, String errorCode) {
        super("Project with the same " + field + " already exists", errorCode, Map.of("value", value));
    }

    public static ProjectAlreadyExistsException name(String value) {
        return new ProjectAlreadyExistsException("name", value, TaskFlowExceptionCodes.Model.Project.ALREADY_EXISTS_NAME);
    }

    public static ProjectAlreadyExistsException code(String value) {
        return new ProjectAlreadyExistsException("code", value, TaskFlowExceptionCodes.Model.Project.ALREADY_EXISTS_CODE);
    }
}
