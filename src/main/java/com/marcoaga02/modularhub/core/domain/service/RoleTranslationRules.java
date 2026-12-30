package com.marcoaga02.modularhub.core.domain.service;

import com.marcoaga02.modularhub.core.api.dto.RoleTranslationDTO;
import com.marcoaga02.modularhub.core.api.exception.role.InvalidRoleTranslationsException;
import com.marcoaga02.modularhub.core.api.exception.role.RoleAlreadyExistsException;
import com.marcoaga02.modularhub.core.domain.model.BaseEntity;
import com.marcoaga02.modularhub.core.domain.model.Language;
import com.marcoaga02.modularhub.core.util.TranslationUtils;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Optional;
import java.util.function.BiFunction;

public final class RoleTranslationRules {

    private RoleTranslationRules() {
        /* This utility class should not be instantiated */
    }

    public static void normalizeTexts(List<RoleTranslationDTO> translations) {
        translations.forEach(translation -> {
            translation.setName(translation.getName().strip());
            translation.setDescription(translation.getDescription().strip());
        });
    }

    public static void checkEveryLanguageOnce(List<RoleTranslationDTO> translations) {
        TranslationUtils.checkEveryLanguageOnce(translations.stream().map(RoleTranslationRules::languageOf).toList(),
                InvalidRoleTranslationsException::duplicated, InvalidRoleTranslationsException::missing);
    }

    public static <R extends BaseEntity> void checkNamesAreFree(List<RoleTranslationDTO> translations,
                                                                BiFunction<Language, String, Optional<R>> findByName,
                                                                @Nullable String excludedUuid) {
        translations.forEach(translation -> {
            Language language = languageOf(translation);

            findByName.apply(language, translation.getName())
                    .filter(existing -> !existing.getUuid().equals(excludedUuid))
                    .ifPresent(existing -> {
                        throw new RoleAlreadyExistsException(translation.getName(), language);
                    });
        });
    }

    private static Language languageOf(RoleTranslationDTO translation) {
        return Language.valueOf(translation.getLanguage().name());
    }
}
