package com.marcoaga02.modularhub.core.api.exception.role;

import com.marcoaga02.modularhub.core.api.exception.ConflictException;
import com.marcoaga02.modularhub.core.api.exception.CoreExceptionCodes;

import java.util.Map;

public class SystemRoleNotEditableException extends ConflictException {

    public SystemRoleNotEditableException(String name) {
        super("System role cannot be modified: " + name, CoreExceptionCodes.Model.Role.SYSTEM_NOT_EDITABLE, Map.of("name", name));
    }
}
