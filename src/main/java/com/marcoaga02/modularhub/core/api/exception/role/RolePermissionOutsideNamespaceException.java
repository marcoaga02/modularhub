package com.marcoaga02.modularhub.core.api.exception.role;

import com.marcoaga02.modularhub.core.api.exception.BadRequestException;
import com.marcoaga02.modularhub.core.api.exception.CoreExceptionCodes;

import java.util.Map;
import java.util.Set;

public class RolePermissionOutsideNamespaceException extends BadRequestException {

    public RolePermissionOutsideNamespaceException(String namespace, Set<String> outside) {
        super("Permissions outside namespace " + namespace + ": " + outside,
                CoreExceptionCodes.Model.Role.PERMISSION_OUTSIDE_NAMESPACE,
                Map.of("namespace", namespace, "permissions", String.join(", ", outside)));
    }
}
