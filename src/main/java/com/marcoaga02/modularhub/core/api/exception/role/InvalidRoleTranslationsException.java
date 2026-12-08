package com.marcoaga02.modularhub.core.api.exception.role;

import com.marcoaga02.modularhub.core.api.exception.BadRequestException;
import com.marcoaga02.modularhub.core.api.exception.CoreExceptionCodes;
import com.marcoaga02.modularhub.core.domain.model.Language;

import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public class InvalidRoleTranslationsException extends BadRequestException {

    private InvalidRoleTranslationsException(String message, String errorCode, Set<Language> languages) {
        super(message + languages, errorCode, Map.of("languages", languages.stream()
                .map(language -> language.name().toLowerCase(Locale.ROOT))
                .sorted()
                .collect(Collectors.joining(", "))));
    }

    public static InvalidRoleTranslationsException missing(Set<Language> languages) {
        return new InvalidRoleTranslationsException("Missing role translations for languages: ",
                CoreExceptionCodes.Model.Role.TRANSLATIONS_MISSING, languages);
    }

    public static InvalidRoleTranslationsException duplicated(Set<Language> languages) {
        return new InvalidRoleTranslationsException("Duplicated role translations for languages: ",
                CoreExceptionCodes.Model.Role.TRANSLATIONS_DUPLICATED, languages);
    }
}
