package com.marcoaga02.modularhub.core.api.exception.role;

import com.marcoaga02.modularhub.core.api.exception.ConflictException;
import com.marcoaga02.modularhub.core.api.exception.CoreExceptionCodes;

import java.util.Map;

public class RoleInUseException extends ConflictException {

    public RoleInUseException(String uuid) {
        super("Role is assigned to active users: " + uuid, CoreExceptionCodes.Model.Role.IN_USE, Map.of());
    }
}
