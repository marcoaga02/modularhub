package com.marcoaga02.modularhub.core.domain.service;

import com.marcoaga02.modularhub.core.api.dto.LanguageDTO;
import com.marcoaga02.modularhub.core.api.dto.RoleTranslationDTO;
import com.marcoaga02.modularhub.core.api.exception.CoreExceptionCodes;
import com.marcoaga02.modularhub.core.api.exception.role.InvalidRoleTranslationsException;
import com.marcoaga02.modularhub.core.api.exception.role.RoleAlreadyExistsException;
import com.marcoaga02.modularhub.core.domain.model.Language;
import com.marcoaga02.modularhub.core.domain.model.Role;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static com.marcoaga02.modularhub.fixture.UserFixtures.role;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RoleTranslationRulesTest {

    private static final String NAME = "Operators";

    @Nested
    class NormalizeTexts {

        @Test
        void normalizeTexts_shouldStripNamesAndDescriptions() {
            RoleTranslationDTO translation = translation(LanguageDTO.EN, " " + NAME + " ").description(" Daily work ");

            RoleTranslationRules.normalizeTexts(List.of(translation));

            assertThat(translation)
                    .extracting(RoleTranslationDTO::getName, RoleTranslationDTO::getDescription)
                    .containsExactly(NAME, "Daily work");
        }
    }

    @Nested
    class CheckEveryLanguageOnce {

        @Test
        void checkEveryLanguageOnce_shouldPass_whenEveryLanguageIsPresentOnce() {
            assertThatCode(() -> RoleTranslationRules.checkEveryLanguageOnce(
                    List.of(translation(LanguageDTO.EN, NAME), translation(LanguageDTO.IT, NAME))))
                    .doesNotThrowAnyException();
        }

        @Test
        void checkEveryLanguageOnce_shouldThrowTranslationsMissing_whenALanguageIsMissing() {
            assertInvalid(List.of(translation(LanguageDTO.EN, NAME)),
                    CoreExceptionCodes.Model.Role.TRANSLATIONS_MISSING);
        }

        @Test
        void checkEveryLanguageOnce_shouldThrowTranslationsDuplicated_whenALanguageIsRepeated() {
            assertInvalid(List.of(translation(LanguageDTO.EN, NAME), translation(LanguageDTO.IT, NAME),
                    translation(LanguageDTO.IT, "Altro")), CoreExceptionCodes.Model.Role.TRANSLATIONS_DUPLICATED);
        }

        private void assertInvalid(List<RoleTranslationDTO> translations, String errorCode) {
            assertThatThrownBy(() -> RoleTranslationRules.checkEveryLanguageOnce(translations))
                    .isInstanceOfSatisfying(InvalidRoleTranslationsException.class, ex -> {
                        assertThat(ex.getErrorCode()).isEqualTo(errorCode);
                        assertThat(ex.getParams()).isEqualTo(Map.of("languages", "it"));
                    });
        }
    }

    @Nested
    class CheckNamesAreFree {

        private final Role existing = role(NAME);

        @Test
        void checkNamesAreFree_shouldPass_whenNoRoleHasTheName() {
            assertThatCode(() -> check("Other", null)).doesNotThrowAnyException();
        }

        @Test
        void checkNamesAreFree_shouldPass_whenTheNameBelongsToTheExcludedRole() {
            assertThatCode(() -> check(NAME, existing.getUuid())).doesNotThrowAnyException();
        }

        @Test
        void checkNamesAreFree_shouldThrowRoleAlreadyExistsException_whenAnotherRoleHasTheName() {
            assertThatThrownBy(() -> check(NAME, "other-uuid"))
                    .isInstanceOfSatisfying(RoleAlreadyExistsException.class, ex ->
                            assertThat(ex.getParams()).isEqualTo(Map.of("name", NAME, "language", "it")));
        }

        private void check(String name, String excludedUuid) {
            RoleTranslationRules.checkNamesAreFree(List.of(translation(LanguageDTO.IT, name)),
                    (language, value) -> Optional.of(existing)
                            .filter(role -> language == Language.IT && value.equals(NAME)), excludedUuid);
        }
    }

    private static RoleTranslationDTO translation(LanguageDTO language, String name) {
        return new RoleTranslationDTO().language(language).name(name).description("description");
    }
}
