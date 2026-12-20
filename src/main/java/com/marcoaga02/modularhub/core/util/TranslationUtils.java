package com.marcoaga02.modularhub.core.util;

import com.marcoaga02.modularhub.core.domain.model.Language;

import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

public final class TranslationUtils {

    private TranslationUtils() {
    }

    public static void checkEveryLanguageOnce(List<Language> languages,
                                              Function<Set<Language>, RuntimeException> duplicated,
                                              Function<Set<Language>, RuntimeException> missing) {
        Set<Language> repeated = languages.stream()
                .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()))
                .entrySet().stream()
                .filter(entry -> entry.getValue() > 1)
                .map(Map.Entry::getKey)
                .collect(Collectors.toCollection(() -> EnumSet.noneOf(Language.class)));

        if (!repeated.isEmpty()) {
            throw duplicated.apply(repeated);
        }

        Set<Language> absent = EnumSet.allOf(Language.class);
        languages.forEach(absent::remove);

        if (!absent.isEmpty()) {
            throw missing.apply(absent);
        }
    }
}
