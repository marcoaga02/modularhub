package com.marcoaga02.modularhub.core.domain.repository;

import com.marcoaga02.modularhub.config.BaseRepositoryTest;
import com.marcoaga02.modularhub.core.domain.model.Language;
import com.marcoaga02.modularhub.core.domain.model.Role;
import com.marcoaga02.modularhub.core.domain.model.RoleTranslation;
import com.marcoaga02.modularhub.core.util.constant.SecurityConstants;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static com.marcoaga02.modularhub.fixture.UserFixtures.adminRole;
import static com.marcoaga02.modularhub.fixture.UserFixtures.role;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RoleRepositoryTest extends BaseRepositoryTest {

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private EntityManager entityManager;

    private Role admin;

    private Role custom;

    @BeforeEach
    void setUp() {
        admin = roleRepository.save(adminRole());
        custom = roleRepository.save(role("Custom", "USER_MANAGEMENT", "REPORTS"));
        entityManager.flush();
        entityManager.clear();
    }

    @Nested
    class ExistsByCodeIsNull {

        @Test
        void existsByCodeIsNull_shouldReturnTrue_whenACustomRoleExists() {
            assertThat(roleRepository.existsByCodeIsNull()).isTrue();
        }

        @Test
        void existsByCodeIsNull_shouldReturnFalse_whenOnlySystemRolesExist() {
            entityManager.remove(entityManager.find(Role.class, custom.getId()));
            entityManager.flush();

            assertThat(roleRepository.existsByCodeIsNull()).isFalse();
        }
    }

    @Nested
    class FindByCode {

        @Test
        void findByCode_shouldReturnTheSystemRole() {
            assertThat(roleRepository.findByCode(SecurityConstants.ADMIN_ROLE_CODE))
                    .map(Role::getUuid)
                    .contains(admin.getUuid());
        }

        @Test
        void findByCode_shouldReturnEmpty_whenNoRoleHasTheCode() {
            assertThat(roleRepository.findByCode("UNKNOWN")).isEmpty();
        }
    }

    @Nested
    class FindWithLockByCode {

        @Test
        void findWithLockByCode_shouldReturnTheSystemRoleLockedForWriting() {
            Role found = roleRepository.findWithLockByCode(SecurityConstants.ADMIN_ROLE_CODE).orElseThrow();

            assertThat(found.getUuid()).isEqualTo(admin.getUuid());
            assertThat(entityManager.getLockMode(found)).isEqualTo(LockModeType.PESSIMISTIC_WRITE);
        }

        @Test
        void findWithLockByCode_shouldReturnEmpty_whenNoRoleHasTheCode() {
            assertThat(roleRepository.findWithLockByCode("UNKNOWN")).isEmpty();
        }
    }

    @Nested
    class FindByUuid {

        @Test
        void findByUuid_shouldReturnTheRoleWithItsPermissions() {
            assertThat(roleRepository.findByUuid(custom.getUuid()))
                    .hasValueSatisfying(found -> assertThat(found.getPermissions())
                            .containsExactlyInAnyOrder("USER_MANAGEMENT", "REPORTS"));
        }

        @Test
        void findByUuid_shouldReturnEmpty_whenUuidIsUnknown() {
            assertThat(roleRepository.findByUuid("unknown")).isEmpty();
        }
    }

    @Nested
    class FindByTranslatedName {

        @Test
        void findByTranslatedName_shouldReturnTheRole_whenNameDiffersOnlyInCase() {
            assertThat(roleRepository.findByTranslatedName(Language.IT, "cUSTOM"))
                    .map(Role::getUuid)
                    .contains(custom.getUuid());
        }

        @Test
        void findByTranslatedName_shouldFindSystemRolesToo() {
            assertThat(roleRepository.findByTranslatedName(Language.EN, "system-ADMIN"))
                    .map(Role::getUuid)
                    .contains(admin.getUuid());
        }

        @Test
        void findByTranslatedName_shouldReturnEmpty_whenTheNameBelongsToAnotherLanguage() {
            Role italian = role("Italiano");
            italian.setTranslations(new HashSet<>(Set.of(
                    new RoleTranslation(Language.IT, "Solo italiano", "Solo in italiano"),
                    new RoleTranslation(Language.EN, "English only", "Only in English"))));
            roleRepository.saveAndFlush(italian);

            assertThat(roleRepository.findByTranslatedName(Language.EN, "Solo italiano")).isEmpty();
        }

        @Test
        void findByTranslatedName_shouldReturnEmpty_whenNameIsOnlySimilar() {
            assertThat(roleRepository.findByTranslatedName(Language.IT, "Custom role")).isEmpty();
        }
    }

    @Nested
    class FindAllByUuidIn {

        @Test
        void findAllByUuidIn_shouldReturnOnlyTheExistingRoles() {
            assertThat(roleRepository.findAllByUuidIn(List.of(admin.getUuid(), "unknown")))
                    .extracting(Role::getUuid)
                    .containsExactly(admin.getUuid());
        }
    }

    @Nested
    class Save {

        @Test
        void save_shouldRejectTheSameNameInTheSameLanguage() {
            assertThatThrownBy(() -> roleRepository.saveAndFlush(role("Custom")))
                    .isInstanceOf(DataIntegrityViolationException.class);
        }

        @Test
        void save_shouldAcceptTheSameNameInDifferentLanguages() {
            Role role = role("Unused");
            role.setTranslations(new HashSet<>(Set.of(
                    new RoleTranslation(Language.IT, "Bilingue", "In due lingue"),
                    new RoleTranslation(Language.EN, "Bilingue", "In two languages"))));

            assertThat(roleRepository.saveAndFlush(role).getTranslations()).hasSize(2);
        }
    }
}
