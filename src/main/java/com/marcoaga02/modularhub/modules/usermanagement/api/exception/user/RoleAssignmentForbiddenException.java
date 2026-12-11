package com.marcoaga02.modularhub.modules.usermanagement.api.exception.user;

import com.marcoaga02.modularhub.core.api.exception.ForbiddenException;
import com.marcoaga02.modularhub.modules.usermanagement.api.exception.UserManagementExceptionCodes;

import java.util.Map;

public class RoleAssignmentForbiddenException extends ForbiddenException {

    public RoleAssignmentForbiddenException() {
        super("Role assignment requires the role assignment permission", UserManagementExceptionCodes.Model.User.ROLE_ASSIGNMENT_FORBIDDEN, Map.of());
    }
}
