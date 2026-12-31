package com.marcoaga02.modularhub.modules.taskdule.domain.service;

import com.marcoaga02.modularhub.core.api.exception.ApplicationException;
import com.marcoaga02.modularhub.core.domain.model.Language;
import com.marcoaga02.modularhub.core.domain.model.User;
import com.marcoaga02.modularhub.core.domain.repository.UserRepository;
import com.marcoaga02.modularhub.core.domain.service.AccountService;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.ProjectMemberCandidateResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.ProjectMemberCreateRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.ProjectMemberResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.ProjectMemberUpdateRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.TaskduleExceptionCodes;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.member.LastProjectAdminException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.member.ProjectAlreadyJoinedException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.member.ProjectMemberAlreadyExistsException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.member.ProjectMemberNotEligibleException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.member.ProjectMemberNotFoundException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.project.ProjectAdminRequiredException;
import com.marcoaga02.modularhub.modules.taskdule.api.mapper.ProjectMemberMapper;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.Project;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.ProjectMember;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.ProjectPermission;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.ProjectRole;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.ProjectMemberRepository;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.TaskRepository;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static com.marcoaga02.modularhub.fixture.ProjectFixtures.member;
import static com.marcoaga02.modularhub.fixture.ProjectFixtures.project;
import static com.marcoaga02.modularhub.fixture.ProjectFixtures.projectAdminRole;
import static com.marcoaga02.modularhub.fixture.ProjectFixtures.projectRole;
import static com.marcoaga02.modularhub.fixture.UserFixtures.user;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProjectMemberServiceTest {

    private static final String PROJECT_UUID = "project-uuid";
    private static final ProjectRole ADMIN = projectAdminRole();
    private static final ProjectRole MEMBER = projectRole("member");
    private static final ProjectRole VIEWER = projectRole("viewer");
    private static final Sort BY_NAME = Sort.by("lastname", "firstname", "username");
    private static final ProjectMemberResponseDTO RESPONSE = new ProjectMemberResponseDTO();

    @Mock
    private ProjectMemberRepository projectMemberRepository;

    @Mock
    private TaskRepository taskRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private ProjectMemberMapper projectMemberMapper;

    @Mock
    private ProjectAccessService projectAccessService;

    @Mock
    private ProjectRoleService projectRoleService;

    @Mock
    private AccountService accountService;

    @Captor
    private ArgumentCaptor<List<ProjectMember>> savedMembers;

    @InjectMocks
    private ProjectMemberService projectMemberService;

    private Project project;

    private User mario;

    private String marioUuid;

    @BeforeEach
    void setUp() {
        project = project("ALPHA");
        mario = user("mario", Language.IT);
        marioUuid = mario.getUuid();
    }

    @Nested
    class GetMembers {

        @Test
        void getMembers_shouldReturnTheMembersOfTheVisibleProject() {
            ProjectMember member = member(project, mario, MEMBER);
            when(projectAccessService.getVisibleProject(PROJECT_UUID)).thenReturn(project);
            when(projectMemberRepository.findMembers(project)).thenReturn(List.of(member));
            when(projectMemberMapper.toDto(member)).thenReturn(RESPONSE);

            assertThat(projectMemberService.getMembers(PROJECT_UUID)).containsExactly(RESPONSE);
        }
    }

    @Nested
    class GetCandidates {

        @Test
        void getCandidates_shouldReturnTheCandidatesOfTheProjectOrderedByName() {
            ProjectMemberCandidateResponseDTO candidate = new ProjectMemberCandidateResponseDTO();
            when(projectAccessService.getAuthorizedProject(PROJECT_UUID, ProjectPermission.MEMBER_MANAGE))
                    .thenReturn(project);
            when(userRepository.findAll(anySpecification(), eq(BY_NAME))).thenReturn(List.of(mario));
            when(projectMemberMapper.toCandidateDto(mario)).thenReturn(candidate);

            assertThat(projectMemberService.getCandidates(PROJECT_UUID)).containsExactly(candidate);
        }
    }

    @Nested
    class AddInitialAdmins {

        @BeforeEach
        void setUp() {
            givenCurrentUser();
            when(projectRoleService.getAdminRole()).thenReturn(ADMIN);
        }

        @Test
        void addInitialAdmins_shouldSaveTheCreatorAndTheUsersWhoJoinEveryProjectAsAdmins() {
            User luisa = user("luisa", Language.IT);
            when(userRepository.findAll(anySpecification())).thenReturn(List.of(luisa));

            projectMemberService.addInitialAdmins(project);

            verify(projectMemberRepository).saveAll(savedMembers.capture());
            assertThat(savedMembers.getValue())
                    .extracting(ProjectMember::getProject, ProjectMember::getUser, ProjectMember::getRole)
                    .containsExactly(tuple(project, mario, ADMIN), tuple(project, luisa, ADMIN));
        }

        @Test
        void addInitialAdmins_shouldSaveTheCreatorOnce_whenTheCreatorJoinsEveryProject() {
            when(userRepository.findAll(anySpecification())).thenReturn(List.of(mario));

            projectMemberService.addInitialAdmins(project);

            verify(projectMemberRepository).saveAll(savedMembers.capture());
            assertThat(savedMembers.getValue()).extracting(ProjectMember::getUser).containsExactly(mario);
        }
    }

    @Nested
    class JoinProject {

        @Test
        void joinProject_shouldSaveTheCurrentUserAsAdminOfTheProject() {
            givenCurrentUser();
            when(projectRoleService.getAdminRole()).thenReturn(ADMIN);
            when(projectAccessService.getJoinableProjectWithLock(PROJECT_UUID)).thenReturn(project);

            projectMemberService.joinProject(PROJECT_UUID);

            ArgumentCaptor<ProjectMember> saved = ArgumentCaptor.forClass(ProjectMember.class);
            verify(projectMemberRepository).save(saved.capture());
            assertThat(saved.getValue())
                    .extracting(ProjectMember::getProject, ProjectMember::getUser, ProjectMember::getRole)
                    .containsExactly(project, mario, ADMIN);
        }

        @Test
        void joinProject_shouldSaveNothing_whenTheUserIsAlreadyAMember() {
            when(projectAccessService.getJoinableProjectWithLock(PROJECT_UUID))
                    .thenThrow(new ProjectAlreadyJoinedException(PROJECT_UUID));

            assertError(() -> projectMemberService.joinProject(PROJECT_UUID), ProjectAlreadyJoinedException.class,
                    TaskduleExceptionCodes.Model.ProjectMember.ALREADY_JOINED);

            verifyNoInteractions(projectMemberRepository);
        }
    }

    @Nested
    class RemoveAllMembers {

        @Test
        void removeAllMembers_shouldDeleteTheMembersOfTheProject() {
            projectMemberService.removeAllMembers(project);

            verify(projectMemberRepository).deleteByProject(project);
        }
    }

    @Nested
    class AddMembers {

        private User luisa;

        @BeforeEach
        void setUp() {
            luisa = user("luisa", Language.IT);
            givenAuthorizedProject();
        }

        @Test
        void addMembers_shouldSaveEveryUserWithTheGivenRole_whenTheyAreAllCandidates() {
            ProjectMemberResponseDTO marioResponse = new ProjectMemberResponseDTO().userId(marioUuid);
            ProjectMemberResponseDTO luisaResponse = new ProjectMemberResponseDTO().userId(luisa.getUuid());
            when(userRepository.findAll(anySpecification(), eq(BY_NAME))).thenReturn(List.of(luisa, mario));
            when(projectRoleService.getRole(MEMBER.getUuid())).thenReturn(MEMBER);
            when(projectMemberRepository.saveAll(anyList())).then(returnsFirstArg());
            when(projectMemberMapper.toDto(any())).thenReturn(luisaResponse, marioResponse);

            assertThat(projectMemberService.addMembers(PROJECT_UUID, request(MEMBER)))
                    .containsExactly(luisaResponse, marioResponse);

            verify(projectMemberRepository).saveAll(savedMembers.capture());
            assertThat(savedMembers.getValue())
                    .extracting(ProjectMember::getProject, ProjectMember::getUser, ProjectMember::getRole)
                    .containsExactly(tuple(project, luisa, MEMBER), tuple(project, mario, MEMBER));
            verify(projectAccessService, never()).requireAdmin(any());
        }

        @Test
        void addMembers_shouldThrowConflictAndSaveNothing_whenOneUserIsAlreadyAMember() {
            when(projectMemberRepository.existsByProjectAndUserUuidIn(project, Set.of(marioUuid, luisa.getUuid())))
                    .thenReturn(true);

            assertError(() -> projectMemberService.addMembers(PROJECT_UUID, request(MEMBER)),
                    ProjectMemberAlreadyExistsException.class, TaskduleExceptionCodes.Model.ProjectMember.ALREADY_EXISTS);

            verify(projectMemberRepository, never()).saveAll(anyList());
        }

        @Test
        void addMembers_shouldThrowBadRequestAndSaveNothing_whenOneUserIsNotACandidate() {
            when(userRepository.findAll(anySpecification(), eq(BY_NAME))).thenReturn(List.of(mario));

            assertError(() -> projectMemberService.addMembers(PROJECT_UUID, request(MEMBER)),
                    ProjectMemberNotEligibleException.class, TaskduleExceptionCodes.Model.ProjectMember.NOT_ELIGIBLE);

            verify(projectMemberRepository, never()).saveAll(anyList());
        }

        @Test
        void addMembers_shouldSaveTheUsersAsAdmins_whenCurrentUserIsAdmin() {
            givenCandidatesAndAdminRole();
            when(projectMemberRepository.saveAll(anyList())).then(returnsFirstArg());

            projectMemberService.addMembers(PROJECT_UUID, request(ADMIN));

            verify(projectAccessService).requireAdmin(project);
            verify(projectMemberRepository).saveAll(savedMembers.capture());
            assertThat(savedMembers.getValue()).extracting(ProjectMember::getRole).containsExactly(ADMIN, ADMIN);
        }

        @Test
        void addMembers_shouldThrowForbiddenAndSaveNothing_whenANonAdminAssignsTheAdminRole() {
            givenCandidatesAndAdminRole();
            givenCurrentUserIsNotAdmin();

            assertAdminRequired(() -> projectMemberService.addMembers(PROJECT_UUID, request(ADMIN)));

            verify(projectMemberRepository, never()).saveAll(anyList());
        }

        private void givenCandidatesAndAdminRole() {
            when(userRepository.findAll(anySpecification(), eq(BY_NAME))).thenReturn(List.of(luisa, mario));
            when(projectRoleService.getRole(ADMIN.getUuid())).thenReturn(ADMIN);
        }

        private ProjectMemberCreateRequestDTO request(ProjectRole role) {
            return new ProjectMemberCreateRequestDTO().userIds(Set.of(marioUuid, luisa.getUuid()))
                    .roleId(role.getUuid());
        }
    }

    @Nested
    class UpdateMember {

        @Test
        void updateMember_shouldPromoteTheMemberWithoutCheckingTheOtherAdmins() {
            ProjectMember member = givenMember(MEMBER);
            when(projectMemberMapper.toDto(member)).thenReturn(RESPONSE);

            assertThat(update(ADMIN)).isSameAs(RESPONSE);

            assertThat(member.getRole()).isEqualTo(ADMIN);
            verify(projectAccessService).requireAdmin(project);
            verify(projectMemberRepository, never()).existsAnotherActiveAdmin(any(), any());
        }

        @Test
        void updateMember_shouldChangeTheRoleWithoutRequiringAnAdmin_whenNeitherRoleIsAdmin() {
            ProjectMember member = givenMember(MEMBER);

            update(VIEWER);

            assertThat(member.getRole()).isEqualTo(VIEWER);
            verify(projectAccessService, never()).requireAdmin(any());
        }

        @Test
        void updateMember_shouldThrowForbiddenAndKeepTheRole_whenANonAdminPromotesAMember() {
            ProjectMember member = givenMember(MEMBER);
            givenCurrentUserIsNotAdmin();

            assertAdminRequired(() -> update(ADMIN));

            assertThat(member.getRole()).isEqualTo(MEMBER);
        }

        @Test
        void updateMember_shouldThrowForbiddenAndKeepTheRole_whenANonAdminDemotesAnAdmin() {
            ProjectMember member = givenMember(ADMIN);
            givenCurrentUserIsNotAdmin();

            assertAdminRequired(() -> update(MEMBER));

            assertThat(member.getRole()).isEqualTo(ADMIN);
            verify(projectMemberRepository, never()).existsAnotherActiveAdmin(any(), any());
        }

        @Test
        void updateMember_shouldAcceptTheSameRole_whenMemberIsTheOnlyAdmin() {
            ProjectMember member = givenMember(ADMIN);

            update(ADMIN);

            assertThat(member.getRole()).isEqualTo(ADMIN);
            verify(projectMemberRepository, never()).existsAnotherActiveAdmin(any(), any());
        }

        @Test
        void updateMember_shouldDemoteTheAdmin_whenAnotherActiveAdminRemains() {
            ProjectMember member = givenMember(ADMIN);
            when(projectMemberRepository.existsAnotherActiveAdmin(project, member)).thenReturn(true);

            update(MEMBER);

            assertThat(member.getRole()).isEqualTo(MEMBER);
            verify(projectAccessService).requireAdmin(project);
        }

        @Test
        void updateMember_shouldThrowForbiddenAndKeepTheRole_whenMemberIsTheLastActiveAdmin() {
            ProjectMember member = givenMember(ADMIN);

            assertError(() -> update(MEMBER),
                    LastProjectAdminException.class, TaskduleExceptionCodes.Model.ProjectMember.LAST_ADMIN);

            assertThat(member.getRole()).isEqualTo(ADMIN);
        }

        @Test
        void updateMember_shouldThrowNotFound_whenUserIsNotAMember() {
            givenNoMember();

            assertError(() -> projectMemberService.updateMember(PROJECT_UUID, marioUuid,
                            new ProjectMemberUpdateRequestDTO().roleId(ADMIN.getUuid())),
                    ProjectMemberNotFoundException.class, TaskduleExceptionCodes.Model.ProjectMember.NOT_FOUND);
        }

        private ProjectMemberResponseDTO update(ProjectRole role) {
            when(projectRoleService.getRole(role.getUuid())).thenReturn(role);

            return projectMemberService.updateMember(PROJECT_UUID, marioUuid,
                    new ProjectMemberUpdateRequestDTO().roleId(role.getUuid()));
        }
    }

    @Nested
    class RemoveMember {

        @Test
        void removeMember_shouldUnassignTheTasksAndDeleteTheMemberWithoutCheckingTheAdmins_whenMemberIsNotAdmin() {
            ProjectMember member = givenMember(MEMBER);

            projectMemberService.removeMember(PROJECT_UUID, marioUuid);

            verify(taskRepository).unassign(project, mario);
            verify(projectMemberRepository).delete(member);
            verify(projectAccessService, never()).requireAdmin(any());
            verify(projectMemberRepository, never()).existsAnotherActiveAdmin(any(), any());
        }

        @Test
        void removeMember_shouldDeleteTheAdmin_whenAnotherActiveAdminRemains() {
            ProjectMember member = givenMember(ADMIN);
            when(projectMemberRepository.existsAnotherActiveAdmin(project, member)).thenReturn(true);

            projectMemberService.removeMember(PROJECT_UUID, marioUuid);

            verify(projectAccessService).requireAdmin(project);
            verify(projectMemberRepository).delete(member);
        }

        @Test
        void removeMember_shouldThrowForbiddenAndKeepTheMember_whenANonAdminRemovesAnAdmin() {
            givenMember(ADMIN);
            givenCurrentUserIsNotAdmin();

            assertAdminRequired(() -> projectMemberService.removeMember(PROJECT_UUID, marioUuid));

            verify(projectMemberRepository, never()).delete(any());
            verifyNoInteractions(taskRepository);
        }

        @Test
        void removeMember_shouldThrowForbiddenAndKeepTheMember_whenMemberIsTheLastActiveAdmin() {
            givenMember(ADMIN);

            assertError(() -> projectMemberService.removeMember(PROJECT_UUID, marioUuid),
                    LastProjectAdminException.class, TaskduleExceptionCodes.Model.ProjectMember.LAST_ADMIN);

            verify(projectMemberRepository, never()).delete(any());
            verifyNoInteractions(taskRepository);
        }

        @Test
        void removeMember_shouldThrowNotFound_whenUserIsNotAMember() {
            givenNoMember();

            assertError(() -> projectMemberService.removeMember(PROJECT_UUID, marioUuid),
                    ProjectMemberNotFoundException.class, TaskduleExceptionCodes.Model.ProjectMember.NOT_FOUND);
        }
    }

    private void givenCurrentUser() {
        when(accountService.getCurrentIdentityId()).thenReturn(mario.getIdentityId());
        when(userRepository.findByIdentityId(mario.getIdentityId())).thenReturn(Optional.of(mario));
    }

    private void givenCurrentUserIsNotAdmin() {
        doThrow(new ProjectAdminRequiredException(PROJECT_UUID)).when(projectAccessService).requireAdmin(project);
    }

    private void givenAuthorizedProject() {
        when(projectAccessService.getAuthorizedProjectWithLock(PROJECT_UUID, ProjectPermission.MEMBER_MANAGE))
                .thenReturn(project);
    }

    private ProjectMember givenMember(ProjectRole role) {
        ProjectMember member = member(project, mario, role);
        givenAuthorizedProject();
        when(projectMemberRepository.findByProjectAndUserUuid(project, marioUuid))
                .thenReturn(Optional.of(member));
        return member;
    }

    private void givenNoMember() {
        givenAuthorizedProject();
        when(projectMemberRepository.findByProjectAndUserUuid(project, marioUuid))
                .thenReturn(Optional.empty());
    }

    private static Specification<User> anySpecification() {
        return ArgumentMatchers.any();
    }

    private static void assertAdminRequired(ThrowingCallable call) {
        assertError(call, ProjectAdminRequiredException.class, TaskduleExceptionCodes.Model.Project.ADMIN_REQUIRED);
    }

    private static void assertError(ThrowingCallable call, Class<? extends ApplicationException> type,
                                    String errorCode) {
        assertThatThrownBy(call)
                .isInstanceOfSatisfying(type, ex -> assertThat(ex.getErrorCode()).isEqualTo(errorCode));
    }
}
