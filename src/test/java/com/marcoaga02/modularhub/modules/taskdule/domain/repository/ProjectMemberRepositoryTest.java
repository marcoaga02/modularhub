package com.marcoaga02.modularhub.modules.taskdule.domain.repository;

import com.marcoaga02.modularhub.config.BaseRepositoryTest;
import com.marcoaga02.modularhub.core.domain.model.Language;
import com.marcoaga02.modularhub.core.domain.model.User;
import com.marcoaga02.modularhub.core.domain.repository.UserRepository;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.Project;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.ProjectMember;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.ProjectRole;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;

import static com.marcoaga02.modularhub.fixture.ProjectFixtures.member;
import static com.marcoaga02.modularhub.fixture.ProjectFixtures.project;
import static com.marcoaga02.modularhub.fixture.ProjectFixtures.projectAdminRole;
import static com.marcoaga02.modularhub.fixture.ProjectFixtures.projectRole;
import static com.marcoaga02.modularhub.fixture.UserFixtures.user;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

class ProjectMemberRepositoryTest extends BaseRepositoryTest {

    @Autowired
    private ProjectMemberRepository projectMemberRepository;

    @Autowired
    private ProjectRepository projectRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ProjectRoleRepository projectRoleRepository;

    @Autowired
    private EntityManager entityManager;

    private Project alpha;

    private Project beta;

    private User mario;

    private User luisa;

    private ProjectRole admin;

    private ProjectRole memberRole;

    @BeforeEach
    void setUp() {
        alpha = projectRepository.save(project("ALPHA"));
        beta = projectRepository.save(project("BETA"));
        mario = userRepository.save(user("mario", Language.IT));
        luisa = userRepository.save(user("luisa", Language.IT));
        admin = projectRoleRepository.save(projectAdminRole());
        memberRole = projectRoleRepository.save(projectRole("member"));
    }

    @Nested
    class FindRole {

        @Test
        void findRole_shouldReturnTheRoleOfTheUserInTheProject() {
            save(alpha, mario, admin);
            save(alpha, luisa, memberRole);
            save(beta, mario, memberRole);

            assertThat(projectMemberRepository.findRole(alpha, mario.getIdentityId())).contains(admin);
        }

        @Test
        void findRole_shouldReturnEmpty_whenUserIsNotAMember() {
            save(beta, mario, admin);

            assertThat(projectMemberRepository.findRole(alpha, mario.getIdentityId())).isEmpty();
        }
    }

    @Nested
    class FindByProjectInAndUserIdentityId {

        @Test
        void findByProjectInAndUserIdentityId_shouldReturnOnlyTheMembershipsOfTheUserInTheGivenProjects() {
            Project gamma = projectRepository.save(project("GAMMA"));
            save(alpha, mario, admin);
            save(alpha, luisa, memberRole);
            save(beta, mario, memberRole);
            save(gamma, mario, memberRole);

            assertThat(projectMemberRepository
                    .findByProjectInAndUserIdentityId(List.of(alpha, beta), mario.getIdentityId()))
                    .extracting(ProjectMember::getProject, ProjectMember::getRole)
                    .containsExactlyInAnyOrder(tuple(alpha, admin), tuple(beta, memberRole));
        }
    }

    @Nested
    class FindMembers {

        @Test
        void findMembers_shouldReturnTheMembersOfTheProjectOrderedByNameIncludingTheDisabledUsers() {
            User disabled = user("disabled", Language.IT);
            disabled.setEnabled(false);
            userRepository.save(disabled);
            save(alpha, mario, admin);
            save(alpha, luisa, memberRole);
            save(alpha, disabled, memberRole);
            save(beta, mario, admin);
            entityManager.flush();
            entityManager.clear();

            assertThat(projectMemberRepository.findMembers(alpha))
                    .extracting(ProjectMember::getUser)
                    .containsExactly(disabled, luisa, mario);
        }
    }

    @Nested
    class FindByProjectAndUserUuid {

        @Test
        void findByProjectAndUserUuid_shouldReturnTheMemberOfTheProject() {
            ProjectMember member = save(alpha, mario, admin);
            save(beta, mario, memberRole);

            assertThat(projectMemberRepository.findByProjectAndUserUuid(alpha, mario.getUuid())).contains(member);
        }

        @Test
        void findByProjectAndUserUuid_shouldReturnEmpty_whenUserIsNotAMemberOfTheProject() {
            save(beta, mario, admin);

            assertThat(projectMemberRepository.findByProjectAndUserUuid(alpha, mario.getUuid())).isEmpty();
        }
    }

    @Nested
    class ExistsAnotherActiveAdmin {

        private ProjectMember mariosMembership;

        @BeforeEach
        void setUp() {
            mariosMembership = save(alpha, mario, admin);
        }

        @Test
        void existsAnotherActiveAdmin_shouldReturnTrue_whenAnotherActiveUserIsAdminOfTheProject() {
            save(alpha, luisa, admin);

            assertThat(projectMemberRepository.existsAnotherActiveAdmin(alpha, mariosMembership)).isTrue();
        }

        @Test
        void existsAnotherActiveAdmin_shouldReturnFalse_whenTheOthersAreOnlyMembersOrAdminsOfOtherProjects() {
            save(alpha, luisa, memberRole);
            save(beta, luisa, admin);

            assertThat(projectMemberRepository.existsAnotherActiveAdmin(alpha, mariosMembership)).isFalse();
        }

        @Test
        void existsAnotherActiveAdmin_shouldReturnFalse_whenTheOtherAdminIsDisabled() {
            save(alpha, luisa, admin);
            luisa.setEnabled(false);

            assertThat(projectMemberRepository.existsAnotherActiveAdmin(alpha, mariosMembership)).isFalse();
        }
    }

    @Nested
    class CountByRole {

        @Test
        void countByRole_shouldCountTheMembersOfEveryProjectWithTheRole() {
            save(alpha, mario, admin);
            save(alpha, luisa, memberRole);
            save(beta, mario, memberRole);

            assertThat(projectMemberRepository.countByRole(memberRole)).isEqualTo(2);
        }
    }

    @Nested
    class CountMembersByRole {

        @Test
        void countMembersByRole_shouldCountTheMembersOfEveryProjectForEachRoleInUse() {
            projectRoleRepository.save(projectRole("unused"));
            save(alpha, mario, admin);
            save(alpha, luisa, memberRole);
            save(beta, mario, memberRole);

            assertThat(projectMemberRepository.countMembersByRole()).containsExactlyInAnyOrder(
                    new RoleMemberCount(admin.getUuid(), 1), new RoleMemberCount(memberRole.getUuid(), 2));
        }
    }

    @Nested
    class DeleteByProject {

        @Test
        void deleteByProject_shouldDeleteOnlyTheMembersOfTheProject() {
            save(alpha, mario, admin);
            save(alpha, luisa, memberRole);
            ProjectMember other = save(beta, mario, admin);

            projectMemberRepository.deleteByProject(alpha);
            entityManager.clear();

            assertThat(projectMemberRepository.findAll()).containsExactly(other);
        }
    }

    @Nested
    class DeleteByUser {

        @Test
        void deleteByUser_shouldDeleteOnlyTheMembershipsOfTheUserInEveryProject() {
            save(alpha, mario, admin);
            save(beta, mario, memberRole);
            ProjectMember other = save(alpha, luisa, memberRole);

            projectMemberRepository.deleteByUser(mario);
            entityManager.clear();

            assertThat(projectMemberRepository.findAll()).containsExactly(other);
        }
    }

    private ProjectMember save(Project project, User user, ProjectRole role) {
        return projectMemberRepository.save(member(project, user, role));
    }
}
