package com.marcoaga02.modularhub.core.api.controller;

import com.marcoaga02.modularhub.config.BaseControllerTest;
import com.marcoaga02.modularhub.core.api.dto.RoleRequestDTO;
import com.marcoaga02.modularhub.core.api.dto.RoleResponseDTO;
import com.marcoaga02.modularhub.core.api.exception.CoreExceptionCodes;
import com.marcoaga02.modularhub.core.api.exception.GlobalExceptionHandler;
import com.marcoaga02.modularhub.core.api.exception.role.ReservedRoleNameException;
import com.marcoaga02.modularhub.core.api.exception.role.RoleAlreadyExistsException;
import com.marcoaga02.modularhub.core.api.exception.role.RoleInUseException;
import com.marcoaga02.modularhub.core.api.exception.role.RoleNotFoundException;
import com.marcoaga02.modularhub.core.api.exception.role.SystemRoleNotEditableException;
import com.marcoaga02.modularhub.core.api.exception.role.UnknownPermissionException;
import com.marcoaga02.modularhub.core.domain.service.RoleService;
import com.marcoaga02.modularhub.core.security.RolePermissions;
import com.marcoaga02.modularhub.core.util.constant.CorePermissions;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tools.jackson.databind.ObjectMapper;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(RoleController.class)
@Import(RolePermissions.class)
class RoleControllerTest extends BaseControllerTest {

    private static final String ROLE_ID = "role-id";
    private static final String ROLE_NAME = "Operators";
    private static final String ROLES = "/roles";
    private static final String ROLE = "/roles/{uuid}";
    private static final String USERS_PERMISSION = "USER_MANAGEMENT";
    private static final String FIELDS = "$.params." + GlobalExceptionHandler.FIELDS_PARAM;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private RoleService roleService;

    @Nested
    class GetAllRoles {

        @Test
        void getAllRoles_shouldReturnOkWithTheRoles() throws Exception {
            when(roleService.getAllRoles()).thenReturn(List.of(response()));

            perform(get(ROLES))
                    .andExpect(status().isOk())
                    .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                    .andExpect(jsonPath("$.length()").value(1))
                    .andExpect(jsonPath("$[0].id").value(ROLE_ID))
                    .andExpect(jsonPath("$[0].name").value(ROLE_NAME))
                    .andExpect(jsonPath("$[0].system").value(false))
                    .andExpect(jsonPath("$[0].permissions[0]").value(USERS_PERMISSION));

            verify(roleService).getAllRoles();
        }
    }

    @Nested
    class GetRoleByUuid {

        @Test
        void getRoleByUuid_shouldReturnOkWithTheRole_whenRoleExists() throws Exception {
            when(roleService.getRoleByUuid(ROLE_ID)).thenReturn(response());

            perform(get(ROLE, ROLE_ID))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(ROLE_ID))
                    .andExpect(jsonPath("$.name").value(ROLE_NAME));

            verify(roleService).getRoleByUuid(ROLE_ID);
        }

        @Test
        void getRoleByUuid_shouldReturnNotFound_whenRoleDoesNotExist() throws Exception {
            when(roleService.getRoleByUuid(ROLE_ID)).thenThrow(new RoleNotFoundException(ROLE_ID));

            perform(get(ROLE, ROLE_ID))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.errorCode").value(CoreExceptionCodes.Model.Role.NOT_FOUND));
        }
    }

    @Nested
    class CreateRole {

        @Test
        void createRole_shouldReturnCreatedWithTheRole_whenRequestIsValid() throws Exception {
            RoleRequestDTO request = request();
            when(roleService.createRole(request)).thenReturn(response());

            perform(json(post(ROLES), request))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.id").value(ROLE_ID));

            verify(roleService).createRole(request);
        }

        @Test
        void createRole_shouldReturnBadRequestWithInvalidFields_whenNameIsBlank() throws Exception {
            perform(json(post(ROLES), request().name(" ")))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errorCode").value(CoreExceptionCodes.Validation.INVALID_FIELDS))
                    .andExpect(jsonPath(FIELDS).value("name"));

            verifyNoInteractions(roleService);
        }

        @Test
        void createRole_shouldReturnBadRequestWithInvalidFields_whenTextsAreTooLong() throws Exception {
            perform(json(post(ROLES), request().name("n".repeat(61)).description("d".repeat(501))))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath(FIELDS, containsInAnyOrder("name", "description")));

            verifyNoInteractions(roleService);
        }

        @Test
        void createRole_shouldAcceptTextsAtTheMaximumLength() throws Exception {
            RoleRequestDTO request = request().name("n".repeat(60)).description("d".repeat(500));
            when(roleService.createRole(request)).thenReturn(response());

            perform(json(post(ROLES), request)).andExpect(status().isCreated());

            verify(roleService).createRole(request);
        }

        @Test
        void createRole_shouldReturnBadRequestWithInvalidFields_whenPermissionsAreNull() throws Exception {
            perform(json(post(ROLES), request().permissions(null)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath(FIELDS).value("permissions"));

            verifyNoInteractions(roleService);
        }

        @Test
        void createRole_shouldReturnBadRequestWithThePrefix_whenNameIsReserved() throws Exception {
            RoleRequestDTO request = request().name("SYSTEM_CUSTOM");
            when(roleService.createRole(request)).thenThrow(new ReservedRoleNameException("SYSTEM_CUSTOM"));

            perform(json(post(ROLES), request))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errorCode").value(CoreExceptionCodes.Model.Role.RESERVED_NAME))
                    .andExpect(jsonPath("$.params.prefix").value("SYSTEM_"));
        }

        @Test
        void createRole_shouldReturnBadRequestWithTheUnknownPermissions_whenAPermissionIsNotInTheCatalog() throws Exception {
            RoleRequestDTO request = request();
            when(roleService.createRole(request)).thenThrow(new UnknownPermissionException(Set.of("REMOVED")));

            perform(json(post(ROLES), request))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errorCode").value(CoreExceptionCodes.Model.Role.UNKNOWN_PERMISSION))
                    .andExpect(jsonPath("$.params.permissions").value("REMOVED"));
        }

        @Test
        void createRole_shouldReturnConflictWithTheName_whenNameIsTaken() throws Exception {
            RoleRequestDTO request = request();
            when(roleService.createRole(request)).thenThrow(new RoleAlreadyExistsException(ROLE_NAME));

            perform(json(post(ROLES), request))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.errorCode").value(CoreExceptionCodes.Model.Role.ALREADY_EXISTS))
                    .andExpect(jsonPath("$.params.name").value(ROLE_NAME));
        }
    }

    @Nested
    class UpdateRole {

        @Test
        void updateRole_shouldReturnOkWithTheRole_whenRequestIsValid() throws Exception {
            RoleRequestDTO request = request();
            when(roleService.updateRole(ROLE_ID, request)).thenReturn(response());

            perform(json(put(ROLE, ROLE_ID), request))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(ROLE_ID));

            verify(roleService).updateRole(ROLE_ID, request);
        }

        @Test
        void updateRole_shouldReturnBadRequestWithInvalidFields_whenNameIsMissing() throws Exception {
            perform(put(ROLE, ROLE_ID).contentType(MediaType.APPLICATION_JSON).content("{\"permissions\": []}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath(FIELDS).value("name"));

            verifyNoInteractions(roleService);
        }

        @Test
        void updateRole_shouldReturnConflict_whenRoleIsASystemRole() throws Exception {
            RoleRequestDTO request = request();
            when(roleService.updateRole(ROLE_ID, request)).thenThrow(new SystemRoleNotEditableException("SYSTEM_ADMIN"));

            perform(json(put(ROLE, ROLE_ID), request))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.errorCode").value(CoreExceptionCodes.Model.Role.SYSTEM_NOT_EDITABLE))
                    .andExpect(jsonPath("$.params.name").value("SYSTEM_ADMIN"));
        }

        @Test
        void updateRole_shouldReturnNotFound_whenRoleDoesNotExist() throws Exception {
            RoleRequestDTO request = request();
            when(roleService.updateRole(ROLE_ID, request)).thenThrow(new RoleNotFoundException(ROLE_ID));

            perform(json(put(ROLE, ROLE_ID), request))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.errorCode").value(CoreExceptionCodes.Model.Role.NOT_FOUND));
        }
    }

    @Nested
    class DeleteRoleByUuid {

        @Test
        void deleteRoleByUuid_shouldReturnNoContent_whenRoleIsDeleted() throws Exception {
            perform(delete(ROLE, ROLE_ID))
                    .andExpect(status().isNoContent())
                    .andExpect(content().string(""));

            verify(roleService).deleteRole(ROLE_ID);
        }

        @Test
        void deleteRoleByUuid_shouldReturnConflictWithTheName_whenRoleIsInUse() throws Exception {
            doThrow(new RoleInUseException(ROLE_NAME)).when(roleService).deleteRole(ROLE_ID);

            perform(delete(ROLE, ROLE_ID))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.errorCode").value(CoreExceptionCodes.Model.Role.IN_USE))
                    .andExpect(jsonPath("$.params.name").value(ROLE_NAME));
        }

        @Test
        void deleteRoleByUuid_shouldReturnConflict_whenRoleIsASystemRole() throws Exception {
            doThrow(new SystemRoleNotEditableException("SYSTEM_ADMIN")).when(roleService).deleteRole(ROLE_ID);

            perform(delete(ROLE, ROLE_ID))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.errorCode").value(CoreExceptionCodes.Model.Role.SYSTEM_NOT_EDITABLE));
        }

        @Test
        void deleteRoleByUuid_shouldReturnNotFound_whenRoleDoesNotExist() throws Exception {
            doThrow(new RoleNotFoundException(ROLE_ID)).when(roleService).deleteRole(ROLE_ID);

            perform(delete(ROLE, ROLE_ID))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.errorCode").value(CoreExceptionCodes.Model.Role.NOT_FOUND));
        }
    }

    private MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, Object body) {
        return request.contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(body));
    }

    private static RoleResponseDTO response() {
        return new RoleResponseDTO()
                .id(ROLE_ID)
                .name(ROLE_NAME)
                .system(false)
                .permissions(new LinkedHashSet<>(List.of(USERS_PERMISSION)));
    }

    private static RoleRequestDTO request() {
        return new RoleRequestDTO()
                .name(ROLE_NAME)
                .description("Day to day operators")
                .permissions(new LinkedHashSet<>(List.of(USERS_PERMISSION)));
    }

    private ResultActions perform(MockHttpServletRequestBuilder request) throws Exception {
        return performWithPermissions(request, CorePermissions.ROLE_MANAGEMENT);
    }
}
