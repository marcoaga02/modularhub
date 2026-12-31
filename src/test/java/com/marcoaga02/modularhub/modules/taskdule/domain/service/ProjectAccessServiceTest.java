package com.marcoaga02.modularhub.modules.taskdule.domain.service;

import com.marcoaga02.modularhub.core.api.exception.ApplicationException;
import com.marcoaga02.modularhub.core.domain.model.Language;
import com.marcoaga02.modularhub.core.domain.model.User;
import com.marcoaga02.modularhub.core.domain.service.AccountService;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.TaskduleExceptionCodes;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.member.ProjectAlreadyJoinedException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.project.ProjectAdminRequiredException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.project.ProjectNotFoundException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.project.ProjectPermissionRequiredException;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.Project;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.ProjectPermission;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.ProjectRole;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.ProjectMemberRepository;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.ProjectRepository;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static com.marcoaga02.modularhub.fixture.ProjectFixtures.member;
import static com.marcoaga02.modularhub.fixture.ProjectFixtures.project;
import static com.marcoaga02.modularhub.fixture.ProjectFixtures.projectAdminRole;
import static com.marcoaga02.modularhub.fixture.ProjectFixtures.projectRole;
import static com.marcoaga02.modularhub.fixture.UserFixtures.user;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProjectAccessServiceTest {

    private static final String IDENTITY_ID = "identity-id";
    private static final ProjectRole ADMIN = projectAdminRole();
    private static final ProjectRole MEMBER = projectRole("member");

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private ProjectMemberRepository projectMemberRepository;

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
        void visibleProjects_shouldFilterByTheCurrentUser() {
            when(accountService.getCurrentIdentityId()).thenReturn(IDENTITY_ID);

            assertThat(projectAccessService.visibleProjects()).isNotNull();
            verify(accountService).getCurrentIdentityId();
        }
    }

    @Nested
    class JoinableProjects {

        @Test
        void joinableProjects_shouldFilterByTheCurrentUser() {
            when(accountService.getCurrentIdentityId()).thenReturn(IDENTITY_ID);

            assertThat(projectAccessService.joinableProjects()).isNotNull();
            verify(accountService).getCurrentIdentityId();
        }
    }

    @Nested
    class GetVisibleProject {

        @Test
        void getVisibleProject_shouldReturnTheProject_whenUserIsAMember() {
            givenProject();
            givenRole(MEMBER);

            assertThat(projectAccessService.getVisibleProject(projectUuid)).isSameAs(project);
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
    class GetAuthorizedProject {

        @Test
        void getAuthorizedProject_shouldReturnTheProject_whenTheRoleHasThePermission() {
            givenProject();
            givenRole(projectRole("editor", ProjectPermission.TASK_UPDATE));

            assertThat(projectAccessService.getAuthorizedProject(projectUuid, ProjectPermission.TASK_UPDATE))
                    .isSameAs(project);
        }

        @ParameterizedTest
        @EnumSource
        void getAuthorizedProject_shouldReturnTheProject_whenUserIsAdmin(ProjectPermission permission) {
            givenProject();
            givenRole(ADMIN);

            assertThat(projectAccessService.getAuthorizedProject(projectUuid, permission)).isSameAs(project);
        }

        @Test
        void getAuthorizedProject_shouldThrowForbidden_whenTheRoleHasOnlyOtherPermissions() {
            givenProject();
            givenRole(projectRole("editor", ProjectPermission.TASK_UPDATE));

            assertError(() -> projectAccessService.getAuthorizedProject(projectUuid, ProjectPermission.TASK_DELETE),
                    ProjectPermissionRequiredException.class, TaskduleExceptionCodes.Model.Project.PERMISSION_REQUIRED);
        }

        @Test
        void getAuthorizedProject_shouldThrowNotFound_whenUserIsNotAMember() {
            givenProject();
            givenRole(null);

            assertNotFound(() -> projectAccessService.getAuthorizedProject(projectUuid, ProjectPermission.TASK_UPDATE));
        }
    }

    @Nested
    class GetAuthorizedProjectWithLock {

        @Test
        void getAuthorizedProjectWithLock_shouldReturnTheProject_whenTheRoleHasThePermission() {
            givenLockedProject();
            givenRole(projectRole("editor", ProjectPermission.TASK_UPDATE));

            assertThat(projectAccessService.getAuthorizedProjectWithLock(projectUuid, ProjectPermission.TASK_UPDATE))
                    .isSameAs(project);
        }

        @ParameterizedTest
        @EnumSource
        void getAuthorizedProjectWithLock_shouldReturnTheProject_whenUserIsAdmin(ProjectPermission permission) {
            givenLockedProject();
            givenRole(ADMIN);

            assertThat(projectAccessService.getAuthorizedProjectWithLock(projectUuid, permission)).isSameAs(project);
        }

        @Test
        void getAuthorizedProjectWithLock_shouldThrowForbidden_whenTheRoleHasOnlyOtherPermissions() {
            givenLockedProject();
            givenRole(projectRole("editor", ProjectPermission.TASK_UPDATE));

            assertError(() -> projectAccessService.getAuthorizedProjectWithLock(projectUuid,
                            ProjectPermission.TASK_DELETE),
                    ProjectPermissionRequiredException.class, TaskduleExceptionCodes.Model.Project.PERMISSION_REQUIRED);
        }

        @Test
        void getAuthorizedProjectWithLock_shouldThrowNotFound_whenUserIsNotAMember() {
            givenLockedProject();
            givenRole(null);

            assertNotFound(() -> projectAccessService.getAuthorizedProjectWithLock(projectUuid,
                            ProjectPermission.TASK_UPDATE));
        }
    }

    @Nested
    class GetAdministeredProjectWithLock {

        @Test
        void getAdministeredProjectWithLock_shouldReturnTheLockedProject_whenUserIsAdmin() {
            givenLockedProject();
            givenRole(ADMIN);

            assertThat(projectAccessService.getAdministeredProjectWithLock(projectUuid)).isSameAs(project);
        }

        @Test
        void getAdministeredProjectWithLock_shouldThrowForbidden_whenUserHasEveryPermissionButIsNotAdmin() {
            givenLockedProject();
            givenRole(projectRole("almost-admin", ProjectPermission.values()));

            assertError(() -> projectAccessService.getAdministeredProjectWithLock(projectUuid),
                    ProjectAdminRequiredException.class, TaskduleExceptionCodes.Model.Project.ADMIN_REQUIRED);
        }

        @Test
        void getAdministeredProjectWithLock_shouldThrowNotFound_whenUserIsNotAMember() {
            givenLockedProject();
            givenRole(null);

            assertNotFound(() -> projectAccessService.getAdministeredProjectWithLock(projectUuid));
        }
    }

    @Nested
    class RequireAdmin {

        @Test
        void requireAdmin_shouldAcceptAnAdminOfTheProject() {
            givenRole(ADMIN);

            assertThatCode(() -> projectAccessService.requireAdmin(project)).doesNotThrowAnyException();
        }

        @Test
        void requireAdmin_shouldThrowForbidden_whenUserHasEveryPermissionButIsNotAdmin() {
            givenRole(projectRole("almost-admin", ProjectPermission.values()));

            assertError(() -> projectAccessService.requireAdmin(project),
                    ProjectAdminRequiredException.class, TaskduleExceptionCodes.Model.Project.ADMIN_REQUIRED);
        }

        @Test
        void requireAdmin_shouldThrowNotFound_whenUserIsNotAMember() {
            givenRole(null);

            assertNotFound(() -> projectAccessService.requireAdmin(project));
        }
    }

    @Nested
    class GetJoinableProjectWithLock {

        @Test
        void getJoinableProjectWithLock_shouldReturnTheLockedProject_whenUserIsNotAMember() {
            givenLockedProject();
            givenRole(null);

            assertThat(projectAccessService.getJoinableProjectWithLock(projectUuid)).isSameAs(project);
        }

        @Test
        void getJoinableProjectWithLock_shouldThrowConflict_whenUserIsAlreadyAMember() {
            givenLockedProject();
            givenRole(MEMBER);

            assertError(() -> projectAccessService.getJoinableProjectWithLock(projectUuid),
                    ProjectAlreadyJoinedException.class, TaskduleExceptionCodes.Model.ProjectMember.ALREADY_JOINED);
        }

        @Test
        void getJoinableProjectWithLock_shouldThrowNotFound_whenProjectDoesNotExist() {
            when(projectRepository.findWithLockByUuidAndDeletedOnIsNull(projectUuid)).thenReturn(Optional.empty());

            assertNotFound(() -> projectAccessService.getJoinableProjectWithLock(projectUuid));
        }
    }

    @Nested
    class GetCurrentUserRole {

        @Test
        void getCurrentUserRole_shouldReturnTheRoleOfTheMember() {
            givenRole(MEMBER);

            assertThat(projectAccessService.getCurrentUserRole(project)).isEqualTo(MEMBER);
        }

        @Test
        void getCurrentUserRole_shouldThrowNotFound_whenUserIsNotAMember() {
            givenRole(null);

            assertNotFound(() -> projectAccessService.getCurrentUserRole(project));
        }
    }

    @Nested
    class GetCurrentUserRoles {

        @Test
        void getCurrentUserRoles_shouldReturnTheRoleInEachProject() {
            User user = user("user", Language.EN);
            Project other = project("BETA");
            when(accountService.getCurrentIdentityId()).thenReturn(IDENTITY_ID);
            when(projectMemberRepository.findByProjectInAndUserIdentityId(List.of(project, other), IDENTITY_ID))
                    .thenReturn(List.of(member(project, user, ADMIN), member(other, user, MEMBER)));

            assertThat(projectAccessService.getCurrentUserRoles(List.of(project, other)))
                    .containsOnlyKeys(project, other)
                    .containsEntry(project, ADMIN)
                    .containsEntry(other, MEMBER);
        }
    }

    private void givenProject() {
        when(projectRepository.findByUuidAndDeletedOnIsNull(projectUuid)).thenReturn(Optional.of(project));
    }

    private void givenLockedProject() {
        when(projectRepository.findWithLockByUuidAndDeletedOnIsNull(projectUuid)).thenReturn(Optional.of(project));
    }

    private void givenRole(ProjectRole role) {
        when(accountService.getCurrentIdentityId()).thenReturn(IDENTITY_ID);
        when(projectMemberRepository.findRole(project, IDENTITY_ID)).thenReturn(Optional.ofNullable(role));
    }

    private static void assertNotFound(ThrowingCallable call) {
        assertError(call, ProjectNotFoundException.class, TaskduleExceptionCodes.Model.Project.NOT_FOUND);
    }

    private static void assertError(ThrowingCallable call, Class<? extends ApplicationException> type,
                                    String errorCode) {
        assertThatThrownBy(call)
                .isInstanceOfSatisfying(type, ex -> assertThat(ex.getErrorCode()).isEqualTo(errorCode));
    }
}
