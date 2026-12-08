package com.marcoaga02.modularhub.core.api.exception.role;

import com.marcoaga02.modularhub.core.api.exception.ConflictException;
import com.marcoaga02.modularhub.core.api.exception.CoreExceptionCodes;
import com.marcoaga02.modularhub.core.domain.model.Language;

import java.util.Locale;
import java.util.Map;

public class RoleAlreadyExistsException extends ConflictException {

    public RoleAlreadyExistsException(String name, Language language) {
        super("Role already exists in " + language + ": " + name, CoreExceptionCodes.Model.Role.ALREADY_EXISTS,
                Map.of("name", name, "language", language.name().toLowerCase(Locale.ROOT)));
    }

}
