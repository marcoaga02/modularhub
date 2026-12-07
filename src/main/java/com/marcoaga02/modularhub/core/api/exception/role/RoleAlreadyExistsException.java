package com.marcoaga02.modularhub.core.api.exception.role;

import com.marcoaga02.modularhub.core.api.exception.ConflictException;
import com.marcoaga02.modularhub.core.api.exception.CoreExceptionCodes;

import java.util.Map;

public class RoleAlreadyExistsException extends ConflictException {

    public RoleAlreadyExistsException(String name) {
        super("Role already exists: " + name, CoreExceptionCodes.Model.Role.ALREADY_EXISTS, Map.of("name", name));
    }

}
