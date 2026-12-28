package com.marcoaga02.modularhub.modules.taskdule.domain.service;

import com.marcoaga02.modularhub.core.domain.model.Language;
import com.marcoaga02.modularhub.core.domain.model.User;
import com.marcoaga02.modularhub.core.domain.service.AccountService;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.TaskduleExceptionCodes;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.project.ProjectAdminRequiredException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.project.ProjectNotFoundException;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.Project;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.ProjectRole;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.ProjectMemberRepository;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.ProjectRepository;
import com.marcoaga02.modularhub.modules.taskdule.security.ProjectPermissions;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static com.marcoaga02.modularhub.fixture.ProjectFixtures.member;
import static com.marcoaga02.modularhub.fixture.ProjectFixtures.project;
import static com.marcoaga02.modularhub.fixture.UserFixtures.user;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProjectAccessServiceTest {

    private static final String IDENTITY_ID = "identity-id";

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private ProjectMemberRepository projectMemberRepository;

    @Mock
    private ProjectPermissions projectPermissions;

    @Mock
    private AccountService accountService;

    @InjectMocks
    private ProjectAccessService projectAccessService;

    private Project project;

    private String projectUuid;

    @BeforeEach
    void setUp() {
        project = project("ALPHA");
        projectUuid = project.getUuid();
    }

    @Nested
    class VisibleProjects {

        @Test
        void visibleProjects_shouldNotDependOnTheCurrentUser_whenUserManagesAllProjects() {
            givenManagerOfAllProjects();

            assertThat(projectAccessService.visibleProjects()).isNotNull();
            verifyNoInteractions(accountService);
        }

        @Test
        void visibleProjects_shouldFilterByTheCurrentUser_whenUserDoesNotManageAllProjects() {
            when(accountService.getCurrentIdentityId()).thenReturn(IDENTITY_ID);

            assertThat(projectAccessService.visibleProjects()).isNotNull();
            verify(accountService).getCurrentIdentityId();
        }
    }

    @Nested
    class GetVisibleProject {

        @Test
        void getVisibleProject_shouldReturnTheProject_whenUserIsAMember() {
            givenProject();
            givenRole(ProjectRole.MEMBER);

            assertThat(projectAccessService.getVisibleProject(projectUuid)).isSameAs(project);
        }

        @Test
        void getVisibleProject_shouldReturnTheProject_whenUserManagesAllProjects() {
            givenProject();
            givenManagerOfAllProjects();

            assertThat(projectAccessService.getVisibleProject(projectUuid)).isSameAs(project);
            verifyNoInteractions(projectMemberRepository);
        }

        @Test
        void getVisibleProject_shouldThrowNotFound_whenUserIsNotAMember() {
            givenProject();
            givenRole(null);

            assertNotFound(() -> projectAccessService.getVisibleProject(projectUuid));
        }

        @Test
        void getVisibleProject_shouldThrowNotFound_whenProjectDoesNotExist() {
            when(projectRepository.findByUuidAndDeletedOnIsNull(projectUuid)).thenReturn(Optional.empty());

            assertNotFound(() -> projectAccessService.getVisibleProject(projectUuid));
        }
    }

    @Nested
    class GetVisibleProjectWithLock {

        @Test
        void getVisibleProjectWithLock_shouldReturnTheLockedProject_whenUserIsAMember() {
            givenLockedProject();
            givenRole(ProjectRole.MEMBER);

            assertThat(projectAccessService.getVisibleProjectWithLock(projectUuid)).isSameAs(project);
        }

        @Test
        void getVisibleProjectWithLock_shouldThrowNotFound_whenUserIsNotAMember() {
            givenLockedProject();
            givenRole(null);

            assertNotFound(() -> projectAccessService.getVisibleProjectWithLock(projectUuid));
        }

        @Test
        void getVisibleProjectWithLock_shouldThrowNotFound_whenProjectDoesNotExist() {
            when(projectRepository.findWithLockByUuidAndDeletedOnIsNull(projectUuid)).thenReturn(Optional.empty());

            assertNotFound(() -> projectAccessService.getVisibleProjectWithLock(projectUuid));
        }
    }

    @Nested
    class GetManageableProject {

        @Test
        void getManageableProject_shouldReturnTheProject_whenUserIsAdminOfTheProject() {
            givenProject();
            givenRole(ProjectRole.ADMIN);

            assertThat(projectAccessService.getManageableProject(projectUuid)).isSameAs(project);
        }

        @Test
        void getManageableProject_shouldThrowForbidden_whenUserIsOnlyAMember() {
            givenProject();
            givenRole(ProjectRole.MEMBER);

            assertAdminRequired(() -> projectAccessService.getManageableProject(projectUuid));
        }

        @Test
        void getManageableProject_shouldThrowNotFound_whenUserIsNotAMember() {
            givenProject();
            givenRole(null);

            assertNotFound(() -> projectAccessService.getManageableProject(projectUuid));
        }
    }

    @Nested
    class GetManageableProjectWithLock {

        @Test
        void getManageableProjectWithLock_shouldReturnTheLockedProject_whenUserIsAdminOfTheProject() {
            givenLockedProject();
            givenRole(ProjectRole.ADMIN);

            assertThat(projectAccessService.getManageableProjectWithLock(projectUuid)).isSameAs(project);
        }

        @Test
        void getManageableProjectWithLock_shouldThrowForbidden_whenUserIsOnlyAMember() {
            givenLockedProject();
            givenRole(ProjectRole.MEMBER);

            assertAdminRequired(() -> projectAccessService.getManageableProjectWithLock(projectUuid));
        }
    }

    @Nested
    class GetRole {

        @Test
        void getRole_shouldReturnTheRoleOfTheMember() {
            givenRole(ProjectRole.MEMBER);

            assertThat(projectAccessService.getRole(project)).isEqualTo(ProjectRole.MEMBER);
        }

        @Test
        void getRole_shouldReturnAdmin_whenUserManagesAllProjects() {
            givenManagerOfAllProjects();

            assertThat(projectAccessService.getRole(project)).isEqualTo(ProjectRole.ADMIN);
        }
    }

    @Nested
    class GetRoles {

        @Test
        void getRoles_shouldReturnTheRoleInEachProject() {
            User user = user("user", Language.EN);
            Project other = project("BETA");
            when(accountService.getCurrentIdentityId()).thenReturn(IDENTITY_ID);
            when(projectMemberRepository.findByProjectInAndUser_IdentityId(List.of(project, other), IDENTITY_ID))
                    .thenReturn(List.of(member(project, user, ProjectRole.ADMIN), member(other, user, ProjectRole.MEMBER)));

            assertThat(projectAccessService.getRoles(List.of(project, other)))
                    .containsOnlyKeys(project, other)
                    .containsEntry(project, ProjectRole.ADMIN)
                    .containsEntry(other, ProjectRole.MEMBER);
        }

        @Test
        void getRoles_shouldReturnAdminForEveryProject_whenUserManagesAllProjects() {
            givenManagerOfAllProjects();

            assertThat(projectAccessService.getRoles(List.of(project)))
                    .containsOnlyKeys(project)
                    .containsEntry(project, ProjectRole.ADMIN);
            verifyNoInteractions(projectMemberRepository);
        }
    }

    private void givenProject() {
        when(projectRepository.findByUuidAndDeletedOnIsNull(projectUuid)).thenReturn(Optional.of(project));
    }

    private void givenLockedProject() {
        when(projectRepository.findWithLockByUuidAndDeletedOnIsNull(projectUuid)).thenReturn(Optional.of(project));
    }

    private void givenManagerOfAllProjects() {
        when(projectPermissions.canManageAllProjects()).thenReturn(true);
    }

    private void givenRole(ProjectRole role) {
        when(accountService.getCurrentIdentityId()).thenReturn(IDENTITY_ID);
        when(projectMemberRepository.findRole(project, IDENTITY_ID)).thenReturn(Optional.ofNullable(role));
    }

    private static void assertNotFound(ThrowingCallable call) {
        assertThatThrownBy(call).isInstanceOfSatisfying(ProjectNotFoundException.class,
                ex -> assertThat(ex.getErrorCode()).isEqualTo(TaskduleExceptionCodes.Model.Project.NOT_FOUND));
    }

    private static void assertAdminRequired(ThrowingCallable call) {
        assertThatThrownBy(call).isInstanceOfSatisfying(ProjectAdminRequiredException.class,
                ex -> assertThat(ex.getErrorCode()).isEqualTo(TaskduleExceptionCodes.Model.Project.ADMIN_REQUIRED));
    }
}
