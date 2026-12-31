package com.marcoaga02.modularhub.modules.usermanagement.api.exception.user;

import com.marcoaga02.modularhub.core.api.exception.ForbiddenException;
import com.marcoaga02.modularhub.modules.usermanagement.api.exception.UserManagementExceptionCodes;

import java.util.Map;

public class AdminRequiredException extends ForbiddenException {

    public AdminRequiredException(String uuid) {
        super("Only an administrator can manage an administrator or assign the role: " + uuid,
                UserManagementExceptionCodes.Model.User.ADMIN_REQUIRED, Map.of());
    }
}
