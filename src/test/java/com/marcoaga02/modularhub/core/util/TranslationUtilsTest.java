package com.marcoaga02.modularhub.core.util;

import com.marcoaga02.modularhub.core.domain.model.Language;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TranslationUtilsTest {

    @Test
    void checkEveryLanguageOnce_shouldPass_whenEveryLanguageIsPresentOnce() {
        assertThatCode(() -> check(List.of(Language.IT, Language.EN))).doesNotThrowAnyException();
    }

    @Test
    void checkEveryLanguageOnce_shouldThrowTheDuplicatedError_whenALanguageIsRepeated() {
        assertThatThrownBy(() -> check(List.of(Language.EN, Language.IT, Language.EN)))
                .isInstanceOf(DuplicatedException.class)
                .hasMessage(Set.of(Language.EN).toString());
    }

    @Test
    void checkEveryLanguageOnce_shouldThrowTheDuplicatedError_whenALanguageIsRepeatedAndAnotherIsMissing() {
        assertThatThrownBy(() -> check(List.of(Language.EN, Language.EN)))
                .isInstanceOf(DuplicatedException.class);
    }

    @Test
    void checkEveryLanguageOnce_shouldThrowTheMissingErrorWithEveryMissingLanguage_whenThereAreNoLanguages() {
        assertThatThrownBy(() -> check(List.of()))
                .isInstanceOf(MissingException.class)
                .hasMessage(Set.of(Language.values()).stream().sorted().toList().toString());
    }

    private static void check(List<Language> languages) {
        TranslationUtils.checkEveryLanguageOnce(languages, DuplicatedException::new, MissingException::new);
    }

    private static final class DuplicatedException extends RuntimeException {

        private DuplicatedException(Set<Language> languages) {
            super(languages.toString());
        }
    }

    private static final class MissingException extends RuntimeException {

        private MissingException(Set<Language> languages) {
            super(languages.toString());
        }
    }
}
