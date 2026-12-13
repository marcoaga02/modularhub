package com.marcoaga02.modularhub.core.util.constant;

import com.marcoaga02.modularhub.core.domain.model.Language;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SecurityConstantsTest {

    @Test
    void adminRoleTexts_shouldDeclareANonBlankNameAndDescriptionForEveryLanguage() {
        assertThat(SecurityConstants.ADMIN_ROLE_TEXTS)
                .containsOnlyKeys(Language.values())
                .allSatisfy((language, text) -> {
                    assertThat(text.name()).isNotBlank();
                    assertThat(text.description()).isNotBlank();
                });
    }
}
