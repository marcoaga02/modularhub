package com.marcoaga02.modularhub.modules.taskdule.domain.repository.specification;

import com.marcoaga02.modularhub.config.BaseRepositoryTest;
import com.marcoaga02.modularhub.core.domain.model.Language;
import com.marcoaga02.modularhub.core.domain.model.Role;
import com.marcoaga02.modularhub.core.domain.model.User;
import com.marcoaga02.modularhub.core.domain.repository.RoleRepository;
import com.marcoaga02.modularhub.core.domain.repository.UserRepository;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.Project;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.ProjectRole;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.ProjectMemberRepository;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.ProjectRepository;
import com.marcoaga02.modularhub.modules.taskdule.util.constant.TaskdulePermissions;
import com.marcoaga02.modularhub.modules.usermanagement.util.constant.UserManagementPermissions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.stream.Stream;

import static com.marcoaga02.modularhub.fixture.ProjectFixtures.member;
import static com.marcoaga02.modularhub.fixture.ProjectFixtures.project;
import static com.marcoaga02.modularhub.fixture.UserFixtures.adminRole;
import static com.marcoaga02.modularhub.fixture.UserFixtures.roleInNamespace;
import static com.marcoaga02.modularhub.fixture.UserFixtures.systemRole;
import static com.marcoaga02.modularhub.fixture.UserFixtures.user;
import static org.assertj.core.api.Assertions.assertThat;

class ProjectCandidateSpecificationTest extends BaseRepositoryTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private ProjectRepository projectRepository;

    @Autowired
    private ProjectMemberRepository projectMemberRepository;

    private Project alpha;

    private Role creators;

    @BeforeEach
    void setUp() {
        alpha = projectRepository.save(project("ALPHA"));
        creators = roleRepository.save(roleInNamespace(TaskdulePermissions.NAMESPACE, "creators",
                TaskdulePermissions.PROJECT_CREATE, TaskdulePermissions.PROJECT_READ));
    }

    @Nested
    class ByProject {

        @Test
        void byProject_shouldReturnOnceEveryUserWithTaskduleAccess() {
            User creator = save("creator", creators);
            User manager = save("manager", roleRepository.save(systemRole(TaskdulePermissions.NAMESPACE)));
            User admin = save("admin", roleRepository.save(adminRole()));
            save("user-manager", roleRepository.save(systemRole(UserManagementPermissions.NAMESPACE)));
            save("user-reader", roleRepository.save(roleInNamespace(UserManagementPermissions.NAMESPACE, "readers",
                    UserManagementPermissions.USER_READ)));
            save("empty-role", roleRepository.save(roleInNamespace(TaskdulePermissions.NAMESPACE, "empty")));
            save("without-roles");

            assertThat(find()).containsExactlyInAnyOrder(creator, manager, admin);
        }

        @Test
        void byProject_shouldExcludeTheDisabledAndTheDeletedUsers() {
            save("disabled", creators).setEnabled(false);
            save("deleted", creators).setDeletedOn(OffsetDateTime.now());

            assertThat(find()).isEmpty();
        }

        @Test
        void byProject_shouldExcludeOnlyTheMembersOfTheProject() {
            User member = save("member", creators);
            User memberOfAnotherProject = save("other", creators);
            Project beta = projectRepository.save(project("BETA"));
            projectMemberRepository.save(member(alpha, member, ProjectRole.MEMBER));
            projectMemberRepository.save(member(beta, memberOfAnotherProject, ProjectRole.ADMIN));

            assertThat(find()).containsExactly(memberOfAnotherProject);
        }

        private List<User> find() {
            return userRepository.findAll(ProjectCandidateSpecification.byProject(alpha));
        }
    }

    @Nested
    class ByUuids {

        @Test
        void byUuids_shouldReturnOnlyTheCandidatesWithTheUuids() {
            User mario = save("mario", creators);
            User luisa = save("luisa", creators);
            save("carla", creators);

            assertThat(find(mario, luisa)).containsExactlyInAnyOrder(mario, luisa);
        }

        @Test
        void byUuids_shouldExcludeTheUsersWithoutTaskdulePermissions() {
            User mario = save("mario", creators);
            User luisa = save("luisa");

            assertThat(find(mario, luisa)).containsExactly(mario);
        }

        private List<User> find(User... users) {
            return userRepository.findAll(ProjectCandidateSpecification.byUuids(alpha,
                    Stream.of(users).map(User::getUuid).toList()));
        }
    }

    private User save(String key, Role... roles) {
        User user = user(key, Language.IT);
        user.getRoles().addAll(List.of(roles));
        return userRepository.save(user);
    }
}
