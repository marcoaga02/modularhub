package com.marcoaga02.modularhub.core.util;

import com.marcoaga02.modularhub.config.BaseRepositoryTest;
import com.marcoaga02.modularhub.core.domain.model.Language;
import com.marcoaga02.modularhub.core.domain.model.User;
import com.marcoaga02.modularhub.core.domain.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;

import static com.marcoaga02.modularhub.fixture.UserFixtures.user;
import static org.assertj.core.api.Assertions.assertThat;

class SearchUtilsTest extends BaseRepositoryTest {

    @Autowired
    private UserRepository userRepository;

    @ParameterizedTest
    @ValueSource(strings = {"Mario", "ari", "MARIO", " mario\t"})
    void containsIgnoreCase_shouldMatchAnyPartIgnoringCaseAndSurroundingSpaces(String text) {
        saveWithFirstnames("Mario", "Luisa");

        assertThat(findFirstnames(text)).containsExactly("Mario");
    }

    @ParameterizedTest
    @CsvSource(quoteCharacter = '"', value = {
            "a_b, a_b, axb",
            "10%, 10%, 100",
            "a\\b, a\\b, ab",
            "\\_, a\\_b, a_b"
    })
    void containsIgnoreCase_shouldMatchTheWildcardsLiterally(String text, String matching, String other) {
        saveWithFirstnames(matching, other);

        assertThat(findFirstnames(text)).containsExactly(matching);
    }

    @Test
    void containsIgnoreCase_shouldReturnEmpty_whenNothingMatches() {
        saveWithFirstnames("Mario", "Luisa");

        assertThat(findFirstnames("viola")).isEmpty();
    }

    private void saveWithFirstnames(String... firstnames) {
        for (String firstname : firstnames) {
            User user = user(firstname, Language.IT);
            user.setFirstname(firstname);
            userRepository.save(user);
        }
    }

    private List<String> findFirstnames(String text) {
        return userRepository.findAll((root, query, cb) ->
                        SearchUtils.containsIgnoreCase(cb, root.get("firstname"), text)).stream()
                .map(User::getFirstname)
                .toList();
    }
}
