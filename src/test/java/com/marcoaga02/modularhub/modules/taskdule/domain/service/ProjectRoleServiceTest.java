package com.marcoaga02.modularhub.modules.taskdule.domain.service;

import com.marcoaga02.modularhub.core.api.dto.LanguageDTO;
import com.marcoaga02.modularhub.core.api.dto.RoleTranslationDTO;
import com.marcoaga02.modularhub.core.api.exception.ApplicationException;
import com.marcoaga02.modularhub.core.api.exception.CoreExceptionCodes;
import com.marcoaga02.modularhub.core.api.exception.role.InvalidRoleTranslationsException;
import com.marcoaga02.modularhub.core.api.exception.role.RoleAlreadyExistsException;
import com.marcoaga02.modularhub.core.api.exception.role.RoleNotFoundException;
import com.marcoaga02.modularhub.core.api.exception.role.SystemRoleNotEditableException;
import com.marcoaga02.modularhub.core.domain.model.Language;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.ProjectRoleRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.ProjectRoleResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.TaskduleExceptionCodes;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.role.ProjectRoleInUseException;
import com.marcoaga02.modularhub.modules.taskdule.api.mapper.ProjectRoleMapper;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.ProjectRole;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.ProjectMemberRepository;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.ProjectRoleRepository;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.RoleMemberCount;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static com.marcoaga02.modularhub.fixture.ProjectFixtures.projectAdminRole;
import static com.marcoaga02.modularhub.fixture.ProjectFixtures.projectRole;
import static com.marcoaga02.modularhub.fixture.ProjectFixtures.projectSystemRole;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProjectRoleServiceTest {

    private static final String UNKNOWN_UUID = "unknown-uuid";
    private static final String NAME = "Editor";
    private static final String NAME_IT = "Redattore";
    private static final ProjectRoleResponseDTO RESPONSE = new ProjectRoleResponseDTO();

    @Mock
    private ProjectRoleRepository projectRoleRepository;

    @Mock
    private ProjectMemberRepository projectMemberRepository;

    @Mock
    private ProjectRoleMapper projectRoleMapper;

    @InjectMocks
    private ProjectRoleService projectRoleService;

    private ProjectRole admin;

    private ProjectRole editor;

    @BeforeEach
    void setUp() {
        admin = projectAdminRole();
        editor = projectRole("editor");
    }

    @Nested
    class GetAllRoles {

        @Test
        void getAllRoles_shouldReturnTheRolesInCreationOrderWithTheirMemberCountOrZero() {
            ProjectRoleResponseDTO adminResponse = new ProjectRoleResponseDTO().id("admin");
            ProjectRoleResponseDTO editorResponse = new ProjectRoleResponseDTO().id("editor");
            when(projectRoleRepository.findAll(Sort.by("id"))).thenReturn(List.of(admin, editor));
            when(projectMemberRepository.countMembersByRole())
                    .thenReturn(List.of(new RoleMemberCount(admin.getUuid(), 3L)));
            when(projectRoleMapper.toResponse(admin, 3L)).thenReturn(adminResponse);
            when(projectRoleMapper.toResponse(editor, 0L)).thenReturn(editorResponse);

            assertThat(projectRoleService.getAllRoles()).containsExactly(adminResponse, editorResponse);
        }
    }

    @Nested
    class GetAdminRole {

        @Test
        void getAdminRole_shouldReturnTheRoleWithTheAdminCode() {
            when(projectRoleRepository.findByCode("ADMIN")).thenReturn(Optional.of(admin));

            assertThat(projectRoleService.getAdminRole()).isSameAs(admin);
        }
    }

    @Nested
    class GetRole {

        @Test
        void getRole_shouldReturnTheRole() {
            givenExisting(editor);

            assertThat(projectRoleService.getRole(editor.getUuid())).isSameAs(editor);
        }

        @Test
        void getRole_shouldThrowNotFound_whenRoleDoesNotExist() {
            assertNotFound(() -> projectRoleService.getRole(UNKNOWN_UUID));
        }
    }

    @Nested
    class CreateRole {

        @Test
        void createRole_shouldSaveTheMappedRoleWithStrippedTextsAndNoMembers() {
            ProjectRoleRequestDTO request = request(" " + NAME + " ", NAME_IT);
            when(projectRoleMapper.updateEntity(eq(request), any(ProjectRole.class))).thenReturn(editor);
            when(projectRoleRepository.save(editor)).thenReturn(editor);
            when(projectRoleMapper.toResponse(editor, 0L)).thenReturn(RESPONSE);

            assertThat(projectRoleService.createRole(request)).isSameAs(RESPONSE);

            assertThat(request.getTranslations().getFirst().getName()).isEqualTo(NAME);
            verify(projectRoleRepository).findByTranslatedName(Language.EN, NAME);
            verify(projectRoleRepository).findByTranslatedName(Language.IT, NAME_IT);
        }

        @Test
        void createRole_shouldThrowConflictAndSaveNothing_whenAnotherRoleHasTheName() {
            when(projectRoleRepository.findByTranslatedName(Language.EN, NAME)).thenReturn(Optional.of(editor));

            assertError(() -> projectRoleService.createRole(request(NAME, NAME_IT)), RoleAlreadyExistsException.class,
                    CoreExceptionCodes.Model.Role.ALREADY_EXISTS, Map.of("name", NAME, "language", "en"));
            verify(projectRoleRepository, never()).save(any());
        }

        @Test
        void createRole_shouldThrowBadRequestAndSaveNothing_whenALanguageIsMissing() {
            ProjectRoleRequestDTO request = new ProjectRoleRequestDTO()
                    .translations(List.of(translation(LanguageDTO.EN, NAME)));

            assertError(() -> projectRoleService.createRole(request), InvalidRoleTranslationsException.class,
                    CoreExceptionCodes.Model.Role.TRANSLATIONS_MISSING, Map.of("languages", "it"));
            verifyNoInteractions(projectRoleRepository, projectRoleMapper);
        }
    }

    @Nested
    class UpdateRole {

        @Test
        void updateRole_shouldApplyTheRequestAndReturnTheRoleWithItsMemberCount_whenItKeepsItsName() {
            ProjectRoleRequestDTO request = request(NAME, NAME_IT);
            givenExisting(editor);
            when(projectRoleRepository.findByTranslatedName(any(), any())).thenReturn(Optional.of(editor));
            when(projectMemberRepository.countByRole(editor)).thenReturn(2L);
            when(projectRoleMapper.toResponse(editor, 2L)).thenReturn(RESPONSE);

            assertThat(projectRoleService.updateRole(editor.getUuid(), request)).isSameAs(RESPONSE);

            verify(projectRoleMapper).updateEntity(request, editor);
            verify(projectRoleRepository, never()).save(any());
        }

        @Test
        void updateRole_shouldThrowConflict_whenAnotherRoleHasTheName() {
            givenExisting(editor);
            when(projectRoleRepository.findByTranslatedName(Language.EN, NAME)).thenReturn(Optional.of(admin));

            assertError(() -> projectRoleService.updateRole(editor.getUuid(), request(NAME, NAME_IT)),
                    RoleAlreadyExistsException.class, CoreExceptionCodes.Model.Role.ALREADY_EXISTS,
                    Map.of("name", NAME, "language", "en"));
            verifyNoInteractions(projectRoleMapper);
        }

        @Test
        void updateRole_shouldThrowConflict_whenRoleIsAdmin() {
            givenExisting(admin);

            assertNotEditable(() -> projectRoleService.updateRole(admin.getUuid(), request(NAME, NAME_IT)));
            verifyNoInteractions(projectRoleMapper);
        }

        @Test
        void updateRole_shouldThrowConflict_whenRoleIsAnotherSystemRole() {
            ProjectRole auditor = projectSystemRole();
            givenExisting(auditor);

            assertNotEditable(() -> projectRoleService.updateRole(auditor.getUuid(), request(NAME, NAME_IT)));
            verifyNoInteractions(projectRoleMapper);
        }

        @Test
        void updateRole_shouldThrowNotFound_whenRoleDoesNotExist() {
            assertNotFound(() -> projectRoleService.updateRole(UNKNOWN_UUID, request(NAME, NAME_IT)));
        }
    }

    @Nested
    class DeleteRole {

        @Test
        void deleteRole_shouldDeleteTheRole_whenItHasNoMembers() {
            givenExisting(editor);
            when(projectMemberRepository.countByRole(editor)).thenReturn(0L);

            projectRoleService.deleteRole(editor.getUuid());

            verify(projectRoleRepository).delete(editor);
        }

        @Test
        void deleteRole_shouldThrowConflictWithTheMemberCount_whenItHasMembers() {
            givenExisting(editor);
            when(projectMemberRepository.countByRole(editor)).thenReturn(1L);

            assertError(() -> projectRoleService.deleteRole(editor.getUuid()), ProjectRoleInUseException.class,
                    TaskduleExceptionCodes.Model.ProjectRole.IN_USE, Map.of("count", 1L));
            verify(projectRoleRepository, never()).delete(any());
        }

        @Test
        void deleteRole_shouldThrowConflict_whenRoleIsAdmin() {
            givenExisting(admin);

            assertNotEditable(() -> projectRoleService.deleteRole(admin.getUuid()));
            verify(projectRoleRepository, never()).delete(any());
        }

        @Test
        void deleteRole_shouldThrowConflict_whenRoleIsAnotherSystemRole() {
            ProjectRole auditor = projectSystemRole();
            givenExisting(auditor);

            assertNotEditable(() -> projectRoleService.deleteRole(auditor.getUuid()));
            verify(projectRoleRepository, never()).delete(any());
        }
    }

    private void givenExisting(ProjectRole role) {
        when(projectRoleRepository.findByUuid(role.getUuid())).thenReturn(Optional.of(role));
    }

    private static ProjectRoleRequestDTO request(String name, String italianName) {
        return new ProjectRoleRequestDTO()
                .translations(List.of(translation(LanguageDTO.EN, name), translation(LanguageDTO.IT, italianName)));
    }

    private static RoleTranslationDTO translation(LanguageDTO language, String name) {
        return new RoleTranslationDTO().language(language).name(name).description("description");
    }

    private static void assertNotFound(ThrowingCallable call) {
        assertError(call, RoleNotFoundException.class, CoreExceptionCodes.Model.Role.NOT_FOUND, Map.of());
    }

    private static void assertNotEditable(ThrowingCallable call) {
        assertError(call, SystemRoleNotEditableException.class, CoreExceptionCodes.Model.Role.SYSTEM_NOT_EDITABLE,
                Map.of());
    }

    private static void assertError(ThrowingCallable call, Class<? extends ApplicationException> type,
                                    String errorCode, Map<String, Object> params) {
        assertThatThrownBy(call).isInstanceOfSatisfying(type, ex -> {
            assertThat(ex.getErrorCode()).isEqualTo(errorCode);
            assertThat(ex.getParams()).isEqualTo(params);
        });
    }
}
