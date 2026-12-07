package com.marcoaga02.modularhub.core.api.exception.identity;

import com.marcoaga02.modularhub.core.api.exception.CoreExceptionCodes;
import com.marcoaga02.modularhub.core.api.exception.ServiceUnavailableException;

import java.util.Map;

public class IdentityProviderUnavailableException extends ServiceUnavailableException {

    public IdentityProviderUnavailableException(String message, Throwable cause) {
        super(message, CoreExceptionCodes.IdentityProvider.ERROR, Map.of(), cause);
    }
}
