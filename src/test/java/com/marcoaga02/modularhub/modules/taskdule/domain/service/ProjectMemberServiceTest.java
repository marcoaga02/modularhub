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
import com.marcoaga02.modularhub.modules.taskdule.api.dto.ProjectRoleDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.TaskduleExceptionCodes;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.member.LastProjectAdminException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.member.ProjectMemberAlreadyExistsException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.member.ProjectMemberNotEligibleException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.member.ProjectMemberNotFoundException;
import com.marcoaga02.modularhub.modules.taskdule.api.mapper.ProjectMemberMapper;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.Project;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.ProjectMember;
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
import static com.marcoaga02.modularhub.fixture.UserFixtures.user;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProjectMemberServiceTest {

    private static final String PROJECT_UUID = "project-uuid";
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
            ProjectMember member = member(project, mario, ProjectRole.MEMBER);
            when(projectAccessService.getVisibleProject(PROJECT_UUID)).thenReturn(project);
            when(projectMemberRepository.findMembers(project)).thenReturn(List.of(member));
            when(projectMemberMapper.toDto(member)).thenReturn(RESPONSE);

            assertThat(projectMemberService.getMembers(PROJECT_UUID)).containsExactly(RESPONSE);
        }
    }

    @Nested
    class GetCandidates {

        @Test
        void getCandidates_shouldReturnTheCandidatesOfTheManageableProjectOrderedByName() {
            ProjectMemberCandidateResponseDTO candidate = new ProjectMemberCandidateResponseDTO();
            when(projectAccessService.getManageableProject(PROJECT_UUID)).thenReturn(project);
            when(userRepository.findAll(anySpecification(), eq(BY_NAME))).thenReturn(List.of(mario));
            when(projectMemberMapper.toCandidateDto(mario)).thenReturn(candidate);

            assertThat(projectMemberService.getCandidates(PROJECT_UUID)).containsExactly(candidate);
        }
    }

    @Nested
    class AddCurrentUserAsAdmin {

        @Test
        void addCurrentUserAsAdmin_shouldSaveTheCurrentUserAsAdminOfTheProject() {
            when(accountService.getCurrentIdentityId()).thenReturn(mario.getIdentityId());
            when(userRepository.findByIdentityId(mario.getIdentityId())).thenReturn(Optional.of(mario));

            projectMemberService.addCurrentUserAsAdmin(project);

            ArgumentCaptor<ProjectMember> saved = ArgumentCaptor.forClass(ProjectMember.class);
            verify(projectMemberRepository).save(saved.capture());
            assertThat(saved.getValue())
                    .extracting(ProjectMember::getProject, ProjectMember::getUser, ProjectMember::getRole)
                    .containsExactly(project, mario, ProjectRole.ADMIN);
        }
    }

    @Nested
    class AddMembers {

        private User luisa;

        @BeforeEach
        void setUp() {
            luisa = user("luisa", Language.IT);
            givenManageableProject();
        }

        @Test
        void addMembers_shouldSaveEveryUserWithTheGivenRole_whenTheyAreAllCandidates() {
            ProjectMemberResponseDTO marioResponse = new ProjectMemberResponseDTO().userId(marioUuid);
            ProjectMemberResponseDTO luisaResponse = new ProjectMemberResponseDTO().userId(luisa.getUuid());
            when(userRepository.findAll(anySpecification(), eq(BY_NAME))).thenReturn(List.of(luisa, mario));
            when(projectMemberMapper.toRole(ProjectRoleDTO.MEMBER)).thenReturn(ProjectRole.MEMBER);
            when(projectMemberRepository.saveAll(anyList())).then(returnsFirstArg());
            when(projectMemberMapper.toDto(any())).thenReturn(luisaResponse, marioResponse);

            assertThat(projectMemberService.addMembers(PROJECT_UUID, request()))
                    .containsExactly(luisaResponse, marioResponse);

            verify(projectMemberRepository).saveAll(savedMembers.capture());
            assertThat(savedMembers.getValue())
                    .extracting(ProjectMember::getProject, ProjectMember::getUser, ProjectMember::getRole)
                    .containsExactly(tuple(project, luisa, ProjectRole.MEMBER), tuple(project, mario, ProjectRole.MEMBER));
        }

        @Test
        void addMembers_shouldThrowConflictAndSaveNothing_whenOneUserIsAlreadyAMember() {
            when(projectMemberRepository.existsByProjectAndUser_UuidIn(project, Set.of(marioUuid, luisa.getUuid())))
                    .thenReturn(true);

            assertError(() -> projectMemberService.addMembers(PROJECT_UUID, request()),
                    ProjectMemberAlreadyExistsException.class, TaskduleExceptionCodes.Model.ProjectMember.ALREADY_EXISTS);

            verify(projectMemberRepository, never()).saveAll(anyList());
        }

        @Test
        void addMembers_shouldThrowBadRequestAndSaveNothing_whenOneUserIsNotACandidate() {
            when(userRepository.findAll(anySpecification(), eq(BY_NAME))).thenReturn(List.of(mario));

            assertError(() -> projectMemberService.addMembers(PROJECT_UUID, request()),
                    ProjectMemberNotEligibleException.class, TaskduleExceptionCodes.Model.ProjectMember.NOT_ELIGIBLE);

            verify(projectMemberRepository, never()).saveAll(anyList());
        }

        private ProjectMemberCreateRequestDTO request() {
            return new ProjectMemberCreateRequestDTO().userIds(Set.of(marioUuid, luisa.getUuid()))
                    .role(ProjectRoleDTO.MEMBER);
        }
    }

    @Nested
    class UpdateMember {

        @Test
        void updateMember_shouldPromoteTheMemberWithoutCheckingTheOtherAdmins() {
            ProjectMember member = givenMember(ProjectRole.MEMBER);
            when(projectMemberMapper.toDto(member)).thenReturn(RESPONSE);

            assertThat(update(ProjectRoleDTO.ADMIN, ProjectRole.ADMIN)).isSameAs(RESPONSE);

            assertThat(member.getRole()).isEqualTo(ProjectRole.ADMIN);
            verify(projectMemberRepository, never()).existsAnotherActiveAdmin(any(), any());
        }

        @Test
        void updateMember_shouldAcceptTheSameRole_whenMemberIsTheOnlyAdmin() {
            ProjectMember member = givenMember(ProjectRole.ADMIN);

            update(ProjectRoleDTO.ADMIN, ProjectRole.ADMIN);

            assertThat(member.getRole()).isEqualTo(ProjectRole.ADMIN);
            verify(projectMemberRepository, never()).existsAnotherActiveAdmin(any(), any());
        }

        @Test
        void updateMember_shouldDemoteTheAdmin_whenAnotherActiveAdminRemains() {
            ProjectMember member = givenMember(ProjectRole.ADMIN);
            when(projectMemberRepository.existsAnotherActiveAdmin(project, member)).thenReturn(true);

            update(ProjectRoleDTO.MEMBER, ProjectRole.MEMBER);

            assertThat(member.getRole()).isEqualTo(ProjectRole.MEMBER);
        }

        @Test
        void updateMember_shouldThrowForbiddenAndKeepTheRole_whenMemberIsTheLastActiveAdmin() {
            ProjectMember member = givenMember(ProjectRole.ADMIN);

            assertError(() -> update(ProjectRoleDTO.MEMBER, ProjectRole.MEMBER),
                    LastProjectAdminException.class, TaskduleExceptionCodes.Model.ProjectMember.LAST_ADMIN);

            assertThat(member.getRole()).isEqualTo(ProjectRole.ADMIN);
        }

        @Test
        void updateMember_shouldThrowNotFound_whenUserIsNotAMember() {
            givenNoMember();

            assertError(() -> projectMemberService.updateMember(PROJECT_UUID, marioUuid,
                            new ProjectMemberUpdateRequestDTO().role(ProjectRoleDTO.ADMIN)),
                    ProjectMemberNotFoundException.class, TaskduleExceptionCodes.Model.ProjectMember.NOT_FOUND);
        }

        private ProjectMemberResponseDTO update(ProjectRoleDTO roleDto, ProjectRole role) {
            when(projectMemberMapper.toRole(roleDto)).thenReturn(role);

            return projectMemberService.updateMember(PROJECT_UUID, marioUuid,
                    new ProjectMemberUpdateRequestDTO().role(roleDto));
        }
    }

    @Nested
    class RemoveMember {

        @Test
        void removeMember_shouldUnassignTheTasksAndDeleteTheMemberWithoutCheckingTheAdmins_whenMemberIsNotAdmin() {
            ProjectMember member = givenMember(ProjectRole.MEMBER);

            projectMemberService.removeMember(PROJECT_UUID, marioUuid);

            verify(taskRepository).unassign(project, mario);
            verify(projectMemberRepository).delete(member);
            verify(projectMemberRepository, never()).existsAnotherActiveAdmin(any(), any());
        }

        @Test
        void removeMember_shouldDeleteTheAdmin_whenAnotherActiveAdminRemains() {
            ProjectMember member = givenMember(ProjectRole.ADMIN);
            when(projectMemberRepository.existsAnotherActiveAdmin(project, member)).thenReturn(true);

            projectMemberService.removeMember(PROJECT_UUID, marioUuid);

            verify(projectMemberRepository).delete(member);
        }

        @Test
        void removeMember_shouldThrowForbiddenAndKeepTheMember_whenMemberIsTheLastActiveAdmin() {
            givenMember(ProjectRole.ADMIN);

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

    private void givenManageableProject() {
        when(projectAccessService.getManageableProjectWithLock(PROJECT_UUID)).thenReturn(project);
    }

    private ProjectMember givenMember(ProjectRole role) {
        ProjectMember member = member(project, mario, role);
        givenManageableProject();
        when(projectMemberRepository.findByProjectAndUser_Uuid(project, marioUuid))
                .thenReturn(Optional.of(member));
        return member;
    }

    private void givenNoMember() {
        givenManageableProject();
        when(projectMemberRepository.findByProjectAndUser_Uuid(project, marioUuid))
                .thenReturn(Optional.empty());
    }

    private static Specification<User> anySpecification() {
        return ArgumentMatchers.any();
    }

    private static void assertError(ThrowingCallable call, Class<? extends ApplicationException> type,
                                    String errorCode) {
        assertThatThrownBy(call)
                .isInstanceOfSatisfying(type, ex -> assertThat(ex.getErrorCode()).isEqualTo(errorCode));
    }
}
