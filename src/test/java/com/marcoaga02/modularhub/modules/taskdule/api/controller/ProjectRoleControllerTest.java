package com.marcoaga02.modularhub.modules.taskdule.api.controller;

import com.marcoaga02.modularhub.config.BaseControllerTest;
import com.marcoaga02.modularhub.core.api.dto.LanguageDTO;
import com.marcoaga02.modularhub.core.api.dto.RoleTranslationDTO;
import com.marcoaga02.modularhub.core.api.exception.CoreExceptionCodes;
import com.marcoaga02.modularhub.core.api.exception.GlobalExceptionHandler;
import com.marcoaga02.modularhub.core.api.exception.role.RoleNotFoundException;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.ProjectPermissionDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.ProjectRoleRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.ProjectRoleResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.TaskduleExceptionCodes;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.role.ProjectRoleInUseException;
import com.marcoaga02.modularhub.modules.taskdule.domain.service.ProjectRoleService;
import com.marcoaga02.modularhub.modules.taskdule.security.ProjectRolePermissions;
import com.marcoaga02.modularhub.modules.taskdule.util.constant.TaskdulePermissions;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Set;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ProjectRoleController.class)
@Import(ProjectRolePermissions.class)
class ProjectRoleControllerTest extends BaseControllerTest {

    private static final String ROLES = "/taskdule/project-roles";
    private static final String ROLE = ROLES + "/{roleUuid}";
    private static final String ROLE_ID = "role-id";
    private static final String FIELDS = "$.params." + GlobalExceptionHandler.FIELDS_PARAM;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private ProjectRoleService projectRoleService;

    @Nested
    class GetAllProjectRoles {

        @Test
        void getAllProjectRoles_shouldReturnTheRoles() throws Exception {
            when(projectRoleService.getAllRoles()).thenReturn(List.of(response()));

            performWithPermissions(get(ROLES), TaskdulePermissions.PROJECT_READ)
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(1))
                    .andExpect(jsonPath("$[0].id").value(ROLE_ID))
                    .andExpect(jsonPath("$[0].permissions", contains("TASK_UPDATE")))
                    .andExpect(jsonPath("$[0].memberCount").value(2));
        }
    }

    @Nested
    class CreateProjectRole {

        @Test
        void createProjectRole_shouldReturnTheCreatedRole() throws Exception {
            when(projectRoleService.createRole(request())).thenReturn(response());

            performWithPermissions(json(post(ROLES), request()), TaskdulePermissions.PROJECT_ROLE_MANAGE)
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.id").value(ROLE_ID));
        }

        @Test
        void createProjectRole_shouldReturnBadRequest_whenTranslationsAndPermissionsAreMissing() throws Exception {
            performWithPermissions(json(post(ROLES), new ProjectRoleRequestDTO().translations(null).permissions(null)),
                    TaskdulePermissions.PROJECT_ROLE_MANAGE)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath(FIELDS, containsInAnyOrder("translations", "permissions")));

            verifyNoInteractions(projectRoleService);
        }

        @Test
        void createProjectRole_shouldReturnBadRequest_whenPermissionsAreEmpty() throws Exception {
            performWithPermissions(json(post(ROLES), request().permissions(Set.of())),
                    TaskdulePermissions.PROJECT_ROLE_MANAGE)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath(FIELDS).value("permissions"));

            verifyNoInteractions(projectRoleService);
        }

        @Test
        void createProjectRole_shouldReturnBadRequest_whenAPermissionDoesNotExist() throws Exception {
            performWithPermissions(post(ROLES).contentType(MediaType.APPLICATION_JSON)
                    .content("{\"translations\": [], \"permissions\": [\"UNKNOWN\"]}"),
                    TaskdulePermissions.PROJECT_ROLE_MANAGE)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errorCode").value(CoreExceptionCodes.Validation.INVALID_REQUEST));

            verifyNoInteractions(projectRoleService);
        }
    }

    @Nested
    class UpdateProjectRole {

        @Test
        void updateProjectRole_shouldReturnTheUpdatedRole() throws Exception {
            when(projectRoleService.updateRole(ROLE_ID, request())).thenReturn(response());

            performWithPermissions(json(put(ROLE, ROLE_ID), request()), TaskdulePermissions.PROJECT_ROLE_MANAGE)
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(ROLE_ID));
        }

        @Test
        void updateProjectRole_shouldReturnBadRequest_whenPermissionsAreEmpty() throws Exception {
            performWithPermissions(json(put(ROLE, ROLE_ID), request().permissions(Set.of())),
                    TaskdulePermissions.PROJECT_ROLE_MANAGE)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath(FIELDS).value("permissions"));

            verifyNoInteractions(projectRoleService);
        }

        @Test
        void updateProjectRole_shouldReturnNotFound_whenRoleDoesNotExist() throws Exception {
            when(projectRoleService.updateRole(ROLE_ID, request())).thenThrow(new RoleNotFoundException(ROLE_ID));

            performWithPermissions(json(put(ROLE, ROLE_ID), request()), TaskdulePermissions.PROJECT_ROLE_MANAGE)
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.errorCode").value(CoreExceptionCodes.Model.Role.NOT_FOUND));
        }
    }

    @Nested
    class DeleteProjectRole {

        @Test
        void deleteProjectRole_shouldDeleteTheRole() throws Exception {
            performWithPermissions(delete(ROLE, ROLE_ID), TaskdulePermissions.PROJECT_ROLE_MANAGE)
                    .andExpect(status().isNoContent());

            verify(projectRoleService).deleteRole(ROLE_ID);
        }

        @Test
        void deleteProjectRole_shouldReturnConflictWithTheMemberCount_whenRoleIsInUse() throws Exception {
            doThrow(new ProjectRoleInUseException(ROLE_ID, 3)).when(projectRoleService).deleteRole(ROLE_ID);

            performWithPermissions(delete(ROLE, ROLE_ID), TaskdulePermissions.PROJECT_ROLE_MANAGE)
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.errorCode").value(TaskduleExceptionCodes.Model.ProjectRole.IN_USE))
                    .andExpect(jsonPath("$.params.count").value(3));
        }
    }

    private MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, Object body) {
        return request.contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(body));
    }

    private static ProjectRoleRequestDTO request() {
        return new ProjectRoleRequestDTO()
                .translations(List.of(
                        new RoleTranslationDTO().language(LanguageDTO.EN).name("Editor").description("Edits"),
                        new RoleTranslationDTO().language(LanguageDTO.IT).name("Redattore").description("Modifica")))
                .permissions(Set.of(ProjectPermissionDTO.TASK_UPDATE));
    }

    private static ProjectRoleResponseDTO response() {
        return new ProjectRoleResponseDTO().id(ROLE_ID).admin(false).system(false)
                .permissions(Set.of(ProjectPermissionDTO.TASK_UPDATE)).memberCount(2L);
    }
}
