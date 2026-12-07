package com.marcoaga02.modularhub.core.api.mapper;

import com.marcoaga02.modularhub.core.api.dto.RoleRequestDTO;
import com.marcoaga02.modularhub.core.api.dto.RoleResponseDTO;
import com.marcoaga02.modularhub.core.api.dto.RoleSummaryDTO;
import com.marcoaga02.modularhub.core.domain.model.Role;
import com.marcoaga02.modularhub.core.util.constant.SecurityConstants;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import static com.marcoaga02.modularhub.fixture.UserFixtures.adminRole;
import static com.marcoaga02.modularhub.fixture.UserFixtures.role;
import static org.assertj.core.api.Assertions.assertThat;

class RoleMapperTest {

    private static final String USERS = "USER_MANAGEMENT";
    private static final String ROLES = "ROLE_MANAGEMENT";

    private final RoleMapper mapper = new RoleMapperImpl();

    @Nested
    class ToSummary {

        @Test
        void toSummary_shouldExposeUuidAsIdNameAndSystemFlag() {
            Role role = adminRole();

            assertThat(mapper.toSummary(role))
                    .extracting(RoleSummaryDTO::getId, RoleSummaryDTO::getName, RoleSummaryDTO::getCode, RoleSummaryDTO::getSystem)
                    .containsExactly(role.getUuid(), SecurityConstants.SYSTEM_ROLE_NAME_PREFIX + SecurityConstants.ADMIN_ROLE_CODE,
                            SecurityConstants.ADMIN_ROLE_CODE, true);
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
        void toResponse_shouldExposeUuidAsIdAndCopyTheOtherFields() {
            Role role = role("custom", USERS);

            assertThat(mapper.toResponse(role))
                    .extracting(RoleResponseDTO::getId, RoleResponseDTO::getName, RoleResponseDTO::getCode,
                            RoleResponseDTO::getDescription, RoleResponseDTO::getSystem, RoleResponseDTO::getPermissions)
                    .containsExactly(role.getUuid(), "custom", null, "description-custom", false, Set.of(USERS));
        }

        @Test
        void toResponse_shouldExposeCodeAndSystemFlag_whenRoleIsASystemRole() {
            assertThat(mapper.toResponse(adminRole()))
                    .extracting(RoleResponseDTO::getCode, RoleResponseDTO::getSystem)
                    .containsExactly(SecurityConstants.ADMIN_ROLE_CODE, true);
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
        void updateEntity_shouldCopyNameDescriptionAndPermissions() {
            Role role = role("old", USERS);

            assertThat(mapper.updateEntity(request("new", ROLES), role)).isSameAs(role);
            assertThat(role)
                    .extracting(Role::getName, Role::getDescription, Role::getPermissions)
                    .containsExactly("new", "new description", Set.of(ROLES));
        }

        @Test
        void updateEntity_shouldReplaceThePermissionsInsideTheSameCollection() {
            Role role = role("old", USERS);
            Set<String> managedPermissions = role.getPermissions();

            mapper.updateEntity(request("new", ROLES), role);

            assertThat(role.getPermissions()).isSameAs(managedPermissions).containsExactly(ROLES);
        }

        @Test
        void updateEntity_shouldKeepCodeAndUuid() {
            Role role = adminRole();
            String uuid = role.getUuid();

            mapper.updateEntity(request("new", ROLES), role);

            assertThat(role)
                    .extracting(Role::getCode, Role::getUuid)
                    .containsExactly(SecurityConstants.ADMIN_ROLE_CODE, uuid);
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

            assertThat(mapper.updateEntity(null, role)).isSameAs(role);
            assertThat(role)
                    .extracting(Role::getName, Role::getPermissions)
                    .containsExactly("old", Set.of(USERS));
        }

        private static RoleRequestDTO request(String name, String... permissions) {
            return new RoleRequestDTO()
                    .name(name)
                    .description(name + " description")
                    .permissions(new LinkedHashSet<>(List.of(permissions)));
        }
    }
}
