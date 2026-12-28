package com.marcoaga02.modularhub.modules.taskdule.api.mapper;

import com.marcoaga02.modularhub.core.domain.model.Language;
import com.marcoaga02.modularhub.core.domain.model.User;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.ProjectMemberCandidateResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.ProjectMemberResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.ProjectRoleDTO;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.ProjectMember;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.ProjectRole;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static com.marcoaga02.modularhub.fixture.ProjectFixtures.member;
import static com.marcoaga02.modularhub.fixture.ProjectFixtures.project;
import static com.marcoaga02.modularhub.fixture.UserFixtures.user;
import static org.assertj.core.api.Assertions.assertThat;

class ProjectMemberMapperTest {

    private final ProjectMemberMapper mapper = new ProjectMemberMapperImpl();

    @Nested
    class ToDto {

        @Test
        void toDto_shouldExposeTheUserAndTheRole() {
            User user = user("mario", Language.IT);

            assertThat(mapper.toDto(member(project("ALPHA"), user, ProjectRole.ADMIN)))
                    .extracting(ProjectMemberResponseDTO::getUserId, ProjectMemberResponseDTO::getFirstname,
                            ProjectMemberResponseDTO::getLastname, ProjectMemberResponseDTO::getUsername,
                            ProjectMemberResponseDTO::getRole)
                    .containsExactly(user.getUuid(), "firstname-mario", "lastname-mario", "username-mario",
                            ProjectRoleDTO.ADMIN);
        }

        @Test
        void toDto_shouldLeaveTheUserFieldsEmpty_whenUserIsNull() {
            assertThat(mapper.toDto(member(project("ALPHA"), null, ProjectRole.MEMBER)))
                    .extracting(ProjectMemberResponseDTO::getUserId, ProjectMemberResponseDTO::getUsername)
                    .containsOnlyNulls();
        }

        @Test
        void toDto_shouldReturnNull_whenMemberIsNull() {
            assertThat(mapper.toDto((ProjectMember) null)).isNull();
        }
    }

    @Nested
    class ToCandidateDto {

        @Test
        void toCandidateDto_shouldExposeOnlyTheIdentityOfTheUser() {
            User user = user("mario", Language.IT);

            assertThat(mapper.toCandidateDto(user))
                    .extracting(ProjectMemberCandidateResponseDTO::getUserId,
                            ProjectMemberCandidateResponseDTO::getFirstname,
                            ProjectMemberCandidateResponseDTO::getLastname,
                            ProjectMemberCandidateResponseDTO::getUsername)
                    .containsExactly(user.getUuid(), "firstname-mario", "lastname-mario", "username-mario");
        }

        @Test
        void toCandidateDto_shouldReturnNull_whenUserIsNull() {
            assertThat(mapper.toCandidateDto(null)).isNull();
        }
    }

    @Nested
    class ToRole {

        @ParameterizedTest
        @EnumSource
        void toRole_shouldKeepTheName(ProjectRoleDTO role) {
            assertThat(mapper.toRole(role)).hasToString(role.name());
        }

        @Test
        void toRole_shouldReturnNull_whenRoleIsNull() {
            assertThat(mapper.toRole(null)).isNull();
        }
    }
}
