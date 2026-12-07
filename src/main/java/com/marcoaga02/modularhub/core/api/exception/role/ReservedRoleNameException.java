package com.marcoaga02.modularhub.core.api.exception.role;

import com.marcoaga02.modularhub.core.api.exception.BadRequestException;
import com.marcoaga02.modularhub.core.api.exception.CoreExceptionCodes;
import com.marcoaga02.modularhub.core.util.constant.SecurityConstants;

import java.util.Map;

public class ReservedRoleNameException extends BadRequestException {

    public ReservedRoleNameException(String name) {
        super("Role name uses the reserved system prefix: " + name, CoreExceptionCodes.Model.Role.RESERVED_NAME,
                Map.of("prefix", SecurityConstants.SYSTEM_ROLE_NAME_PREFIX));
    }
}
