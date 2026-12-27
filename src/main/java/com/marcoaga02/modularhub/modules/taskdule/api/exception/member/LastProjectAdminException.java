package com.marcoaga02.modularhub.modules.taskdule.api.exception.member;

import com.marcoaga02.modularhub.core.api.exception.ForbiddenException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.TaskduleExceptionCodes;

import java.util.Map;

public class LastProjectAdminException extends ForbiddenException {

    public LastProjectAdminException(String uuid) {
        super("Operation would leave the project with no active admin, user: " + uuid,
                TaskduleExceptionCodes.Model.ProjectMember.LAST_ADMIN, Map.of());
    }
}
