package com.marcoaga02.modularhub.modules.taskdule.domain.service;

import com.marcoaga02.modularhub.core.domain.model.Language;
import com.marcoaga02.modularhub.core.domain.service.AccountService;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.JoinableProjectResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.ProjectCreateRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.ProjectCriteriaDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.ProjectResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.ProjectUpdateRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.TaskduleExceptionCodes;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.project.ProjectAlreadyExistsException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.project.ProjectAdminRequiredException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.project.ProjectNotFoundException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.project.ProjectPermissionRequiredException;
import com.marcoaga02.modularhub.modules.taskdule.api.mapper.ProjectMapper;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.Project;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.ProjectPermission;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.ProjectRole;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.ProjectRepository;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

import static com.marcoaga02.modularhub.fixture.ProjectFixtures.project;
import static com.marcoaga02.modularhub.fixture.ProjectFixtures.projectAdminRole;
import static com.marcoaga02.modularhub.fixture.ProjectFixtures.projectRole;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProjectServiceTest {

    private static final String UNKNOWN_UUID = "unknown-uuid";
    private static final String CURRENT_IDENTITY_ID = "current-identity-id";
    private static final String NAME = "Alpha";
    private static final String CODE = "ALPHA";
    private static final ProjectRole ADMIN = projectAdminRole();
    private static final ProjectRole MEMBER = projectRole("member");

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private ProjectMapper projectMapper;

    @Mock
    private AccountService accountService;

    @Mock
    private WorkflowService workflowService;

    @Mock
    private ProjectAccessService projectAccessService;

    @Mock
    private ProjectMemberService projectMemberService;

    @InjectMocks
    private ProjectService projectService;

    private Project existingProject;

    @BeforeEach
    void setUp() {
        existingProject = project(CODE);
    }

    @Nested
    class GetAllProjects {

        @Test
        void getAllProjects_shouldReturnThePageMappedWithTheRoleInEachProject_whenProjectsMatch() {
            Pageable pageable = PageRequest.of(1, 2);
            Project otherProject = project("BETA");
            ProjectResponseDTO existingDto = new ProjectResponseDTO().id("existing");
            ProjectResponseDTO otherDto = new ProjectResponseDTO().id("other");
            when(projectRepository.findAll(anySpecification(), eq(pageable)))
                    .thenReturn(new PageImpl<>(List.of(existingProject, otherProject), pageable, 5));
            when(projectAccessService.visibleProjects()).thenReturn(Specification.unrestricted());
            when(projectAccessService.getCurrentUserRoles(List.of(existingProject, otherProject)))
                    .thenReturn(Map.of(existingProject, ADMIN, otherProject, MEMBER));
            when(projectMapper.toDto(existingProject, ADMIN)).thenReturn(existingDto);
            when(projectMapper.toDto(otherProject, MEMBER)).thenReturn(otherDto);

            Page<ProjectResponseDTO> result = projectService.getAllProjects(new ProjectCriteriaDTO("text"), pageable);

            assertThat(result.getContent()).containsExactly(existingDto, otherDto);
            assertThat(result.getTotalElements()).isEqualTo(5);
            assertThat(result.getPageable()).isEqualTo(pageable);
        }
    }

    @Nested
    class GetJoinableProjects {

        @Test
        void getJoinableProjects_shouldReturnTheMappedPage() {
            Pageable pageable = PageRequest.of(0, 1);
            JoinableProjectResponseDTO dto = new JoinableProjectResponseDTO().id("joinable");
            when(projectAccessService.joinableProjects()).thenReturn(Specification.unrestricted());
            when(projectRepository.findAll(anySpecification(), eq(pageable)))
                    .thenReturn(new PageImpl<>(List.of(existingProject), pageable, 3));
            when(projectMapper.toJoinableDto(existingProject)).thenReturn(dto);

            Page<JoinableProjectResponseDTO> result =
                    projectService.getJoinableProjects(new ProjectCriteriaDTO("text"), pageable);

            assertThat(result.getContent()).containsExactly(dto);
            assertThat(result.getTotalElements()).isEqualTo(3);
        }
    }

    @Nested
    class GetProject {

        @Test
        void getProject_shouldReturnTheProjectMappedWithTheRoleOfTheUser_whenTheProjectIsVisible() {
            ProjectResponseDTO responseDto = new ProjectResponseDTO().id("existing");
            when(projectAccessService.getVisibleProject(existingProject.getUuid())).thenReturn(existingProject);
            when(projectAccessService.getCurrentUserRole(existingProject)).thenReturn(MEMBER);
            when(projectMapper.toDto(existingProject, MEMBER)).thenReturn(responseDto);

            ProjectResponseDTO result = projectService.getProject(existingProject.getUuid());

            assertThat(result).isSameAs(responseDto);
            verify(projectAccessService).getVisibleProject(existingProject.getUuid());
        }

        @Test
        void getProject_shouldThrowNotFound_whenTheProjectIsNotVisible() {
            when(projectAccessService.getVisibleProject(UNKNOWN_UUID))
                    .thenThrow(new ProjectNotFoundException(UNKNOWN_UUID));

            assertThatThrownBy(() -> projectService.getProject(UNKNOWN_UUID))
                    .isInstanceOfSatisfying(ProjectNotFoundException.class, ex -> {
                        assertThat(ex.getErrorCode()).isEqualTo(TaskduleExceptionCodes.Model.Project.NOT_FOUND);
                        assertThat(ex).hasMessage("Project not found: " + UNKNOWN_UUID);
                    });

            verifyNoInteractions(projectMapper);
        }
    }

    @Nested
    class CreateProject {

        @Test
        void createProject_shouldSaveTheMappedProjectWithTheStrippedNameCopyTheDefaultWorkflowAndAddTheInitialAdmins_whenNameAndCodeAreFree() {
            ProjectCreateRequestDTO dto = createRequest("  " + NAME + " ");
            ProjectResponseDTO responseDto = new ProjectResponseDTO().id("created");
            Project saved = project(CODE);
            when(projectRepository.saveAndFlush(any(Project.class))).thenReturn(saved);
            when(projectAccessService.getCurrentUserRole(saved)).thenReturn(ADMIN);
            when(projectMapper.toDto(saved, ADMIN)).thenReturn(responseDto);
            when(accountService.getCurrentLanguage()).thenReturn(Language.IT);

            ProjectResponseDTO result = projectService.createProject(dto);

            assertThat(result).isSameAs(responseDto);
            assertThat(dto.getName()).isEqualTo(NAME);
            verify(projectRepository).existsByNameIgnoreCaseAndDeletedOnIsNull(NAME);
            verify(projectRepository).existsByCode(CODE);
            ArgumentCaptor<Project> captor = ArgumentCaptor.forClass(Project.class);
            verify(projectMapper).updateEntity(eq(dto), captor.capture());
            verify(projectRepository).saveAndFlush(captor.getValue());
            verify(workflowService).copyDefaultWorkflow(saved, Language.IT);
            verify(projectMemberService).addInitialAdmins(saved);
        }

        @Test
        void createProject_shouldThrowConflictAndSaveNothing_whenAnActiveProjectHasTheSameName() {
            when(projectRepository.existsByNameIgnoreCaseAndDeletedOnIsNull(NAME)).thenReturn(true);

            assertConflict(() -> projectService.createProject(createRequest(NAME)),
                    TaskduleExceptionCodes.Model.Project.ALREADY_EXISTS_NAME, NAME);

            verify(projectRepository, never()).saveAndFlush(any());
            verifyNoInteractions(workflowService, projectMemberService);
        }

        @Test
        void createProject_shouldThrowConflictAndSaveNothing_whenAnyProjectHasTheSameCode() {
            when(projectRepository.existsByCode(CODE)).thenReturn(true);

            assertConflict(() -> projectService.createProject(createRequest(NAME)),
                    TaskduleExceptionCodes.Model.Project.ALREADY_EXISTS_CODE, CODE);

            verify(projectRepository, never()).saveAndFlush(any());
            verifyNoInteractions(workflowService, projectMemberService);
        }
    }

    @Nested
    class UpdateProject {

        @Test
        void updateProject_shouldUpdateTheProjectWithTheStrippedName_whenNameIsFree() {
            mockExistingProject();
            ProjectUpdateRequestDTO dto = new ProjectUpdateRequestDTO().name(" " + NAME + "\t");
            ProjectResponseDTO responseDto = new ProjectResponseDTO().id("updated");
            when(projectAccessService.getCurrentUserRole(existingProject)).thenReturn(MEMBER);
            when(projectMapper.toDto(existingProject, MEMBER)).thenReturn(responseDto);

            ProjectResponseDTO result = projectService.updateProject(existingProject.getUuid(), dto);

            assertThat(result).isSameAs(responseDto);
            assertThat(dto.getName()).isEqualTo(NAME);
            verify(projectRepository).existsByNameIgnoreCaseAndDeletedOnIsNullAndUuidNot(NAME, existingProject.getUuid());
            verify(projectMapper).updateEntity(dto, existingProject);
        }

        @Test
        void updateProject_shouldThrowConflictAndNotUpdateTheProject_whenAnotherActiveProjectHasTheSameName() {
            mockExistingProject();
            when(projectRepository.existsByNameIgnoreCaseAndDeletedOnIsNullAndUuidNot(NAME, existingProject.getUuid()))
                    .thenReturn(true);

            assertConflict(() -> projectService.updateProject(existingProject.getUuid(),
                            new ProjectUpdateRequestDTO().name(NAME)),
                    TaskduleExceptionCodes.Model.Project.ALREADY_EXISTS_NAME, NAME);

            verify(projectMapper, never()).updateEntity(any(ProjectUpdateRequestDTO.class), any());
        }

        @Test
        void updateProject_shouldThrowForbiddenAndNotUpdateTheProject_whenTheUserLacksThePermission() {
            when(projectAccessService.getAuthorizedProject(existingProject.getUuid(), ProjectPermission.PROJECT_UPDATE))
                    .thenThrow(new ProjectPermissionRequiredException(existingProject.getUuid(),
                            ProjectPermission.PROJECT_UPDATE));

            assertThatThrownBy(() -> projectService.updateProject(existingProject.getUuid(),
                    new ProjectUpdateRequestDTO().name(NAME)))
                    .isInstanceOf(ProjectPermissionRequiredException.class);

            verifyNoInteractions(projectMapper);
        }
    }

    @Nested
    class DeleteProject {

        @Test
        void deleteProject_shouldSoftDeleteProjectWithCurrentIdentityAndRemoveItsMembers_whenProjectExists() {
            when(projectAccessService.getAdministeredProjectWithLock(existingProject.getUuid()))
                    .thenReturn(existingProject);
            when(accountService.getCurrentIdentityId()).thenReturn(CURRENT_IDENTITY_ID);
            OffsetDateTime before = OffsetDateTime.now();

            projectService.deleteProject(existingProject.getUuid());

            assertThat(existingProject.getDeletedBy()).isEqualTo(CURRENT_IDENTITY_ID);
            assertThat(existingProject.getDeletedOn()).isBetween(before, OffsetDateTime.now());
            verify(projectMemberService).removeAllMembers(existingProject);
        }

        @Test
        void deleteProject_shouldThrowForbiddenAndKeepTheProject_whenTheUserIsNotAdminOfTheProject() {
            when(projectAccessService.getAdministeredProjectWithLock(existingProject.getUuid()))
                    .thenThrow(new ProjectAdminRequiredException(existingProject.getUuid()));

            assertThatThrownBy(() -> projectService.deleteProject(existingProject.getUuid()))
                    .isInstanceOfSatisfying(ProjectAdminRequiredException.class, ex -> assertThat(ex.getErrorCode())
                            .isEqualTo(TaskduleExceptionCodes.Model.Project.ADMIN_REQUIRED));

            assertThat(existingProject.getDeletedOn()).isNull();
            verifyNoInteractions(projectMemberService);
        }
    }

    private static Specification<Project> anySpecification() {
        return ArgumentMatchers.any();
    }

    private void mockExistingProject() {
        when(projectAccessService.getAuthorizedProject(existingProject.getUuid(), ProjectPermission.PROJECT_UPDATE))
                .thenReturn(existingProject);
    }

    private static ProjectCreateRequestDTO createRequest(String name) {
        return new ProjectCreateRequestDTO().name(name).description("description").code(CODE);
    }

    private static void assertConflict(ThrowingCallable call, String errorCode, String value) {
        assertThatThrownBy(call)
                .isInstanceOfSatisfying(ProjectAlreadyExistsException.class, ex -> {
                    assertThat(ex.getErrorCode()).isEqualTo(errorCode);
                    assertThat(ex.getParams()).containsEntry("value", value);
                });
    }
}
