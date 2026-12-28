package com.marcoaga02.modularhub.modules.taskdule.api.exception.member;

import com.marcoaga02.modularhub.core.api.exception.NotFoundException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.TaskduleExceptionCodes;

import java.util.Map;

public class ProjectMemberNotFoundException extends NotFoundException {

    public ProjectMemberNotFoundException(String uuid) {
        super("Project member not found, user: " + uuid,
                TaskduleExceptionCodes.Model.ProjectMember.NOT_FOUND, Map.of());
    }
}
