package com.marcoaga02.modularhub.core.api.exception;

import java.util.Map;

public class InternalStateException extends ApplicationException {

    public InternalStateException(String message) {
        super(message, CoreExceptionCodes.Internal.ERROR, Map.of());
    }
}
