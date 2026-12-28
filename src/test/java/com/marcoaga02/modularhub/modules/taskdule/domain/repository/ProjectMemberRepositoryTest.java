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
    private EntityManager entityManager;

    private Project alpha;

    private Project beta;

    private User mario;

    private User luisa;

    @BeforeEach
    void setUp() {
        alpha = projectRepository.save(project("ALPHA"));
        beta = projectRepository.save(project("BETA"));
        mario = userRepository.save(user("mario", Language.IT));
        luisa = userRepository.save(user("luisa", Language.IT));
    }

    @Nested
    class FindRole {

        @Test
        void findRole_shouldReturnTheRoleOfTheUserInTheProject() {
            save(alpha, mario, ProjectRole.ADMIN);
            save(alpha, luisa, ProjectRole.MEMBER);
            save(beta, mario, ProjectRole.MEMBER);

            assertThat(projectMemberRepository.findRole(alpha, mario.getIdentityId())).contains(ProjectRole.ADMIN);
        }

        @Test
        void findRole_shouldReturnEmpty_whenUserIsNotAMember() {
            save(beta, mario, ProjectRole.ADMIN);

            assertThat(projectMemberRepository.findRole(alpha, mario.getIdentityId())).isEmpty();
        }
    }

    @Nested
    class FindByProjectInAndUserIdentityId {

        @Test
        void findByProjectInAndUserIdentityId_shouldReturnOnlyTheMembershipsOfTheUserInTheGivenProjects() {
            Project gamma = projectRepository.save(project("GAMMA"));
            save(alpha, mario, ProjectRole.ADMIN);
            save(alpha, luisa, ProjectRole.MEMBER);
            save(beta, mario, ProjectRole.MEMBER);
            save(gamma, mario, ProjectRole.MEMBER);

            assertThat(projectMemberRepository
                    .findByProjectInAndUser_IdentityId(List.of(alpha, beta), mario.getIdentityId()))
                    .extracting(ProjectMember::getProject, ProjectMember::getRole)
                    .containsExactlyInAnyOrder(tuple(alpha, ProjectRole.ADMIN), tuple(beta, ProjectRole.MEMBER));
        }
    }

    @Nested
    class FindMembers {

        @Test
        void findMembers_shouldReturnTheMembersOfTheProjectOrderedByNameIncludingTheDisabledUsers() {
            User disabled = user("disabled", Language.IT);
            disabled.setEnabled(false);
            userRepository.save(disabled);
            save(alpha, mario, ProjectRole.ADMIN);
            save(alpha, luisa, ProjectRole.MEMBER);
            save(alpha, disabled, ProjectRole.MEMBER);
            save(beta, mario, ProjectRole.ADMIN);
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
            ProjectMember member = save(alpha, mario, ProjectRole.ADMIN);
            save(beta, mario, ProjectRole.MEMBER);

            assertThat(projectMemberRepository.findByProjectAndUser_Uuid(alpha, mario.getUuid())).contains(member);
        }

        @Test
        void findByProjectAndUserUuid_shouldReturnEmpty_whenUserIsNotAMemberOfTheProject() {
            save(beta, mario, ProjectRole.ADMIN);

            assertThat(projectMemberRepository.findByProjectAndUser_Uuid(alpha, mario.getUuid())).isEmpty();
        }
    }

    @Nested
    class ExistsAnotherActiveAdmin {

        private ProjectMember admin;

        @BeforeEach
        void setUp() {
            admin = save(alpha, mario, ProjectRole.ADMIN);
        }

        @Test
        void existsAnotherActiveAdmin_shouldReturnTrue_whenAnotherActiveUserIsAdminOfTheProject() {
            save(alpha, luisa, ProjectRole.ADMIN);

            assertThat(projectMemberRepository.existsAnotherActiveAdmin(alpha, admin)).isTrue();
        }

        @Test
        void existsAnotherActiveAdmin_shouldReturnFalse_whenTheOthersAreOnlyMembersOrAdminsOfOtherProjects() {
            save(alpha, luisa, ProjectRole.MEMBER);
            save(beta, luisa, ProjectRole.ADMIN);

            assertThat(projectMemberRepository.existsAnotherActiveAdmin(alpha, admin)).isFalse();
        }

        @Test
        void existsAnotherActiveAdmin_shouldReturnFalse_whenTheOtherAdminIsDisabled() {
            save(alpha, luisa, ProjectRole.ADMIN);
            luisa.setEnabled(false);

            assertThat(projectMemberRepository.existsAnotherActiveAdmin(alpha, admin)).isFalse();
        }
    }

    @Nested
    class DeleteByUser {

        @Test
        void deleteByUser_shouldDeleteOnlyTheMembershipsOfTheUserInEveryProject() {
            save(alpha, mario, ProjectRole.ADMIN);
            save(beta, mario, ProjectRole.MEMBER);
            ProjectMember other = save(alpha, luisa, ProjectRole.MEMBER);

            projectMemberRepository.deleteByUser(mario);
            entityManager.clear();

            assertThat(projectMemberRepository.findAll()).containsExactly(other);
        }
    }

    private ProjectMember save(Project project, User user, ProjectRole role) {
        return projectMemberRepository.save(member(project, user, role));
    }
}
