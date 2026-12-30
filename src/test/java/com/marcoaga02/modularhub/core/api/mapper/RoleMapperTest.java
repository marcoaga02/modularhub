package com.marcoaga02.modularhub.core.api.mapper;

import com.marcoaga02.modularhub.core.api.dto.LanguageDTO;
import com.marcoaga02.modularhub.core.api.dto.RoleCreateRequestDTO;
import com.marcoaga02.modularhub.core.api.dto.RoleResponseDTO;
import com.marcoaga02.modularhub.core.api.dto.RoleSummaryDTO;
import com.marcoaga02.modularhub.core.api.dto.RoleTranslationDTO;
import com.marcoaga02.modularhub.core.api.dto.RoleUpdateRequestDTO;
import com.marcoaga02.modularhub.core.domain.model.Language;
import com.marcoaga02.modularhub.core.domain.model.Role;
import com.marcoaga02.modularhub.core.domain.model.RoleTranslation;
import com.marcoaga02.modularhub.core.util.constant.CorePermissions;
import com.marcoaga02.modularhub.core.util.constant.SecurityConstants;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import static com.marcoaga02.modularhub.fixture.UserFixtures.adminRole;
import static com.marcoaga02.modularhub.fixture.UserFixtures.role;
import static com.marcoaga02.modularhub.fixture.UserFixtures.roleInNamespace;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

class RoleMapperTest {

    private static final String USERS = "USER_MANAGEMENT:USER_READ";
    private static final String ROLES = CorePermissions.ROLE_MANAGEMENT;
    private static final String USERS_NAMESPACE = "USER_MANAGEMENT";
    private static final String OTHER_NAMESPACE = "OTHER";

    private final RoleMapper mapper = new RoleMapperImpl();

    @Nested
    class ToSummary {

        @Test
        void toSummary_shouldExposeUuidAsIdNamespaceAdminAndSystemFlags() {
            Role role = adminRole();

            assertThat(mapper.toSummary(role))
                    .extracting(RoleSummaryDTO::getId, RoleSummaryDTO::getNamespace, RoleSummaryDTO::getAdmin,
                            RoleSummaryDTO::getSystem)
                    .containsExactly(role.getUuid(), CorePermissions.NAMESPACE, true, true);
        }

        @Test
        void toSummary_shouldMapEveryTranslation() {
            Role role = role("custom");
            role.setTranslations(Set.of(new RoleTranslation(Language.IT, "Personalizzato", "Descrizione")));

            assertThat(mapper.toSummary(role).getTranslations())
                    .extracting(RoleTranslationDTO::getLanguage, RoleTranslationDTO::getName, RoleTranslationDTO::getDescription)
                    .containsExactly(tuple(LanguageDTO.IT, "Personalizzato", "Descrizione"));
        }

        @Test
        void toSummary_shouldMarkCustomRolesAsNotSystem() {
            assertThat(mapper.toSummary(role("custom")).getSystem()).isFalse();
        }

        @Test
        void toSummary_shouldReturnNull_whenRoleIsNull() {
            assertThat(mapper.toSummary(null)).isNull();
        }
    }

    @Nested
    class ToResponse {

        @Test
        void toResponse_shouldExposeUuidAsIdAndCopyTheOtherFieldsButNotTheUserCount() {
            Role role = roleInNamespace(USERS_NAMESPACE, "custom", USERS);

            assertThat(mapper.toResponse(role))
                    .extracting(RoleResponseDTO::getId, RoleResponseDTO::getNamespace, RoleResponseDTO::getAdmin,
                            RoleResponseDTO::getSystem, RoleResponseDTO::getPermissions, RoleResponseDTO::getUserCount)
                    .containsExactly(role.getUuid(), USERS_NAMESPACE, false, false, Set.of(USERS), null);
        }

        @Test
        void toResponse_shouldMapEveryTranslation() {
            Role role = role("custom");
            role.setTranslations(Set.of(new RoleTranslation(Language.EN, "Custom", "Custom description")));

            assertThat(mapper.toResponse(role).getTranslations())
                    .extracting(RoleTranslationDTO::getLanguage, RoleTranslationDTO::getName, RoleTranslationDTO::getDescription)
                    .containsExactly(tuple(LanguageDTO.EN, "Custom", "Custom description"));
        }

        @Test
        void toResponse_shouldExposeOnlyTheSystemFlag_whenRoleIsASystemRoleOtherThanAdmin() {
            Role role = role("users");
            role.setCode(USERS_NAMESPACE);

            assertThat(mapper.toResponse(role))
                    .extracting(RoleResponseDTO::getAdmin, RoleResponseDTO::getSystem)
                    .containsExactly(false, true);
        }

        @Test
        void toResponse_shouldCopyThePermissions_soThatChangingTheDtoDoesNotTouchTheEntity() {
            Role role = role("custom", USERS);

            mapper.toResponse(role).getPermissions().add(ROLES);

            assertThat(role.getPermissions()).containsExactly(USERS);
        }

        @Test
        void toResponse_shouldReturnEmptyPermissions_whenRolePermissionsAreNull() {
            Role role = role("custom");
            role.setPermissions(null);

            assertThat(mapper.toResponse(role).getPermissions()).isEmpty();
        }

        @Test
        void toResponse_shouldReturnNull_whenRoleIsNull() {
            assertThat(mapper.toResponse(null)).isNull();
        }
    }

    @Nested
    class UpdateEntity {

        @Test
        void updateEntity_shouldCopyTranslationsAndPermissions() {
            Role role = role("old", USERS);

            assertThat(mapper.updateEntity(request("new", ROLES), role)).isSameAs(role);
            assertThat(role.getTranslations())
                    .extracting(RoleTranslation::getLanguage, RoleTranslation::getName, RoleTranslation::getDescription)
                    .containsExactlyInAnyOrder(
                            tuple(Language.EN, "new", "new description"),
                            tuple(Language.IT, "new-it", "new descrizione"));
            assertThat(role.getPermissions()).containsExactly(ROLES);
        }

        @Test
        void updateEntity_shouldReplaceTranslationsAndPermissionsInsideTheSameCollections() {
            Role role = role("old", USERS);
            Set<RoleTranslation> managedTranslations = role.getTranslations();
            Set<String> managedPermissions = role.getPermissions();

            mapper.updateEntity(request("new", ROLES), role);

            assertThat(role.getTranslations()).isSameAs(managedTranslations).hasSize(2);
            assertThat(role.getPermissions()).isSameAs(managedPermissions).containsExactly(ROLES);
        }

        @Test
        void updateEntity_shouldKeepCodeNamespaceAndUuid() {
            Role role = adminRole();
            String uuid = role.getUuid();

            mapper.updateEntity(request("new", ROLES), role);

            assertThat(role)
                    .extracting(Role::getCode, Role::getNamespace, Role::getUuid)
                    .containsExactly(SecurityConstants.ADMIN_ROLE_CODE, CorePermissions.NAMESPACE, uuid);
        }

        @Test
        void updateEntity_shouldCreateThePermissionSet_whenRolePermissionsAreNull() {
            Role role = role("old");
            role.setPermissions(null);

            mapper.updateEntity(request("new", ROLES), role);

            assertThat(role.getPermissions()).containsExactly(ROLES);
        }

        @Test
        void updateEntity_shouldClearThePermissions_whenRequestPermissionsAreNull() {
            Role role = role("old", USERS);

            mapper.updateEntity(request("new").permissions(null), role);

            assertThat(role.getPermissions()).isNull();
        }

        @Test
        void updateEntity_shouldLeaveTheRoleUntouched_whenRequestIsNull() {
            Role role = role("old", USERS);
            Set<RoleTranslation> translations = Set.copyOf(role.getTranslations());

            assertThat(mapper.updateEntity((RoleUpdateRequestDTO) null, role)).isSameAs(role);
            assertThat(role.getTranslations()).isEqualTo(translations);
            assertThat(role.getPermissions()).containsExactly(USERS);
        }

        private static RoleUpdateRequestDTO request(String name, String... permissions) {
            return new RoleUpdateRequestDTO()
                    .translations(translationDtos(name))
                    .permissions(new LinkedHashSet<>(List.of(permissions)));
        }
    }

    @Nested
    class UpdateEntityFromCreateRequest {

        @Test
        void updateEntity_shouldCopyNamespaceTranslationsAndPermissions() {
            Role role = new Role();

            assertThat(mapper.updateEntity(request(USERS_NAMESPACE, "new", USERS), role)).isSameAs(role);
            assertThat(role)
                    .extracting(Role::getNamespace, Role::getPermissions, Role::getCode)
                    .containsExactly(USERS_NAMESPACE, Set.of(USERS), null);
            assertThat(role.getTranslations())
                    .extracting(RoleTranslation::getLanguage, RoleTranslation::getName, RoleTranslation::getDescription)
                    .containsExactlyInAnyOrder(
                            tuple(Language.EN, "new", "new description"),
                            tuple(Language.IT, "new-it", "new descrizione"));
        }

        @Test
        void updateEntity_shouldKeepCodeAndUuid() {
            Role role = adminRole();
            String uuid = role.getUuid();

            mapper.updateEntity(request(OTHER_NAMESPACE, "new", ROLES), role);

            assertThat(role)
                    .extracting(Role::getCode, Role::getUuid)
                    .containsExactly(SecurityConstants.ADMIN_ROLE_CODE, uuid);
        }

        @Test
        void updateEntity_shouldLeaveTheRoleUntouched_whenRequestIsNull() {
            Role role = roleInNamespace(USERS_NAMESPACE, "old", USERS);

            assertThat(mapper.updateEntity((RoleCreateRequestDTO) null, role)).isSameAs(role);
            assertThat(role)
                    .extracting(Role::getNamespace, Role::getPermissions)
                    .containsExactly(USERS_NAMESPACE, Set.of(USERS));
        }

        private static RoleCreateRequestDTO request(String namespace, String name, String... permissions) {
            return new RoleCreateRequestDTO()
                    .namespace(namespace)
                    .translations(translationDtos(name))
                    .permissions(new LinkedHashSet<>(List.of(permissions)));
        }
    }

    private static List<RoleTranslationDTO> translationDtos(String name) {
        return new ArrayList<>(List.of(
                new RoleTranslationDTO().language(LanguageDTO.EN).name(name).description(name + " description"),
                new RoleTranslationDTO().language(LanguageDTO.IT).name(name + "-it").description(name + " descrizione")));
    }
}
