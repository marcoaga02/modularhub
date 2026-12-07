package com.marcoaga02.modularhub.core.api.exception.identity;

import com.marcoaga02.modularhub.core.api.exception.BadRequestException;
import com.marcoaga02.modularhub.core.api.exception.CoreExceptionCodes;

import java.util.Map;

public class IdentityInvalidRequestException extends BadRequestException {

    public IdentityInvalidRequestException(String message, Throwable cause) {
        super(message, CoreExceptionCodes.IdentityProvider.INVALID_REQUEST, Map.of(), cause);
    }
}
