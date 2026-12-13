package com.marcoaga02.modularhub.core.api.exception.role;

import com.marcoaga02.modularhub.core.api.exception.BadRequestException;
import com.marcoaga02.modularhub.core.api.exception.CoreExceptionCodes;

import java.util.Map;

public class UnknownRoleNamespaceException extends BadRequestException {

    public UnknownRoleNamespaceException(String namespace) {
        super("Unknown role namespace: " + namespace, CoreExceptionCodes.Model.Role.UNKNOWN_NAMESPACE,
                Map.of("namespace", namespace));
    }
}
