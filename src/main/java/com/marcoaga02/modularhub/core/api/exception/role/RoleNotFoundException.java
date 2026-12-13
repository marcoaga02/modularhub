package com.marcoaga02.modularhub.core.api.exception.role;

import com.marcoaga02.modularhub.core.api.exception.CoreExceptionCodes;
import com.marcoaga02.modularhub.core.api.exception.NotFoundException;

import java.util.Map;

public class RoleNotFoundException extends NotFoundException {

    public RoleNotFoundException(String uuid) {
        super("Role not found: " + uuid, CoreExceptionCodes.Model.Role.NOT_FOUND, Map.of());
    }
}
