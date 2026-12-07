package com.marcoaga02.modularhub.core.api.exception.role;

import com.marcoaga02.modularhub.core.api.exception.BadRequestException;
import com.marcoaga02.modularhub.core.api.exception.CoreExceptionCodes;

import java.util.Map;
import java.util.Set;

public class UnknownPermissionException extends BadRequestException {

    public UnknownPermissionException(Set<String> unknown) {
        super("Unknown permissions: " + unknown, CoreExceptionCodes.Model.Role.UNKNOWN_PERMISSION,
                Map.of("permissions", String.join(", ", unknown)));
    }
}
