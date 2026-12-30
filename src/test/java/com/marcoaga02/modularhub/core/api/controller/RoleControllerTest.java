package com.marcoaga02.modularhub.core.api.controller;

import com.marcoaga02.modularhub.config.BaseControllerTest;
import com.marcoaga02.modularhub.core.api.dto.LanguageDTO;
import com.marcoaga02.modularhub.core.api.dto.RoleCreateRequestDTO;
import com.marcoaga02.modularhub.core.api.dto.RoleResponseDTO;
import com.marcoaga02.modularhub.core.api.dto.RoleTranslationDTO;
import com.marcoaga02.modularhub.core.api.dto.RoleUpdateRequestDTO;
import com.marcoaga02.modularhub.core.api.exception.CoreExceptionCodes;
import com.marcoaga02.modularhub.core.api.exception.GlobalExceptionHandler;
import com.marcoaga02.modularhub.core.api.exception.role.InvalidRoleTranslationsException;
import com.marcoaga02.modularhub.core.api.exception.role.RoleAlreadyExistsException;
import com.marcoaga02.modularhub.core.api.exception.role.RoleInUseException;
import com.marcoaga02.modularhub.core.api.exception.role.RoleNotFoundException;
import com.marcoaga02.modularhub.core.api.exception.role.RolePermissionOutsideNamespaceException;
import com.marcoaga02.modularhub.core.api.exception.role.SystemRoleNotEditableException;
import com.marcoaga02.modularhub.core.api.exception.role.UnknownPermissionException;
import com.marcoaga02.modularhub.core.api.exception.role.UnknownRoleNamespaceException;
import com.marcoaga02.modularhub.core.domain.model.Language;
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

import java.util.ArrayList;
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
    private static final String USERS_PERMISSION = "USER_MANAGEMENT:USER_READ";
    private static final String NAMESPACE = "USER_MANAGEMENT";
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
                    .andExpect(jsonPath("$[0].translations[0].language").value("en"))
                    .andExpect(jsonPath("$[0].translations[0].name").value(ROLE_NAME))
                    .andExpect(jsonPath("$[0].system").value(false))
                    .andExpect(jsonPath("$[0].userCount").value(3))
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
                    .andExpect(jsonPath("$.translations[0].name").value(ROLE_NAME))
                    .andExpect(jsonPath("$.userCount").value(3));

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
            RoleCreateRequestDTO request = createRequest();
            when(roleService.createRole(request)).thenReturn(response());

            perform(json(post(ROLES), request))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.id").value(ROLE_ID));

            verify(roleService).createRole(request);
        }

        @Test
        void createRole_shouldReturnBadRequestWithInvalidFields_whenATranslatedNameIsBlank() throws Exception {
            perform(json(post(ROLES), createRequest(translation(LanguageDTO.EN, ROLE_NAME), translation(LanguageDTO.IT, " "))))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errorCode").value(CoreExceptionCodes.Validation.INVALID_FIELDS))
                    .andExpect(jsonPath(FIELDS).value("translations[1].name"));

            verifyNoInteractions(roleService);
        }

        @Test
        void createRole_shouldReturnBadRequestWithInvalidFields_whenATranslatedDescriptionIsBlank() throws Exception {
            perform(json(post(ROLES), createRequest(translation(LanguageDTO.EN, ROLE_NAME).description(" "))))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errorCode").value(CoreExceptionCodes.Validation.INVALID_FIELDS))
                    .andExpect(jsonPath(FIELDS).value("translations[0].description"));

            verifyNoInteractions(roleService);
        }

        @Test
        void createRole_shouldReturnBadRequestWithInvalidFields_whenATranslatedDescriptionIsMissing() throws Exception {
            perform(json(post(ROLES), createRequest(translation(LanguageDTO.EN, ROLE_NAME).description(null))))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath(FIELDS).value("translations[0].description"));

            verifyNoInteractions(roleService);
        }

        @Test
        void createRole_shouldReturnBadRequestWithInvalidFields_whenTextsAreTooLong() throws Exception {
            perform(json(post(ROLES), createRequest(translation(LanguageDTO.EN, "n".repeat(61)).description("d".repeat(501)))))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath(FIELDS, containsInAnyOrder("translations[0].name", "translations[0].description")));

            verifyNoInteractions(roleService);
        }

        @Test
        void createRole_shouldAcceptTextsAtTheMaximumLength() throws Exception {
            RoleCreateRequestDTO request = createRequest(translation(LanguageDTO.EN, "n".repeat(60)).description("d".repeat(500)));
            when(roleService.createRole(request)).thenReturn(response());

            perform(json(post(ROLES), request)).andExpect(status().isCreated());

            verify(roleService).createRole(request);
        }

        @Test
        void createRole_shouldReturnBadRequestWithInvalidFields_whenPermissionsAreNull() throws Exception {
            perform(json(post(ROLES), createRequest().permissions(null)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath(FIELDS).value("permissions"));

            verifyNoInteractions(roleService);
        }

        @Test
        void createRole_shouldReturnBadRequestWithInvalidFields_whenPermissionsAreEmpty() throws Exception {
            perform(json(post(ROLES), createRequest().permissions(Set.of())))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath(FIELDS).value("permissions"));

            verifyNoInteractions(roleService);
        }

        @Test
        void createRole_shouldReturnBadRequestWithInvalidFields_whenTranslationsAreMissing() throws Exception {
            perform(json(post(ROLES), createRequest().translations(null)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath(FIELDS).value("translations"));

            verifyNoInteractions(roleService);
        }

        @Test
        void createRole_shouldReturnBadRequestWithInvalidFields_whenTranslationsAreEmpty() throws Exception {
            perform(json(post(ROLES), createRequest(new RoleTranslationDTO[0])))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath(FIELDS).value("translations"));

            verifyNoInteractions(roleService);
        }

        @Test
        void createRole_shouldReturnBadRequestWithInvalidFields_whenALanguageIsNull() throws Exception {
            perform(json(post(ROLES), createRequest(translation(null, ROLE_NAME))))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath(FIELDS).value("translations[0].language"));

            verifyNoInteractions(roleService);
        }

        @Test
        void createRole_shouldReturnBadRequestWithInvalidFields_whenNamespaceIsBlank() throws Exception {
            perform(json(post(ROLES), createRequest().namespace(" ")))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath(FIELDS).value("namespace"));

            verifyNoInteractions(roleService);
        }

        @Test
        void createRole_shouldReturnBadRequestWithTheNamespace_whenNamespaceIsUnknown() throws Exception {
            RoleCreateRequestDTO request = createRequest();
            when(roleService.createRole(request)).thenThrow(new UnknownRoleNamespaceException(NAMESPACE));

            perform(json(post(ROLES), request))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errorCode").value(CoreExceptionCodes.Model.Role.UNKNOWN_NAMESPACE))
                    .andExpect(jsonPath("$.params.namespace").value(NAMESPACE));
        }

        @Test
        void createRole_shouldReturnBadRequestWithNamespaceAndPermissions_whenAPermissionIsOutsideTheNamespace() throws Exception {
            RoleCreateRequestDTO request = createRequest();
            when(roleService.createRole(request))
                    .thenThrow(new RolePermissionOutsideNamespaceException(NAMESPACE, Set.of(CorePermissions.ROLE_MANAGEMENT)));

            perform(json(post(ROLES), request))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errorCode").value(CoreExceptionCodes.Model.Role.PERMISSION_OUTSIDE_NAMESPACE))
                    .andExpect(jsonPath("$.params.namespace").value(NAMESPACE))
                    .andExpect(jsonPath("$.params.permissions").value(CorePermissions.ROLE_MANAGEMENT));
        }

        @Test
        void createRole_shouldReturnBadRequestWithTheLanguages_whenATranslationIsMissing() throws Exception {
            RoleCreateRequestDTO request = createRequest(translation(LanguageDTO.EN, ROLE_NAME));
            when(roleService.createRole(request)).thenThrow(InvalidRoleTranslationsException.missing(Set.of(Language.IT)));

            perform(json(post(ROLES), request))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errorCode").value(CoreExceptionCodes.Model.Role.TRANSLATIONS_MISSING))
                    .andExpect(jsonPath("$.params.languages").value("it"));
        }

        @Test
        void createRole_shouldReturnBadRequestWithTheLanguages_whenATranslationIsDuplicated() throws Exception {
            RoleCreateRequestDTO request = createRequest();
            when(roleService.createRole(request)).thenThrow(InvalidRoleTranslationsException.duplicated(Set.of(Language.EN)));

            perform(json(post(ROLES), request))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errorCode").value(CoreExceptionCodes.Model.Role.TRANSLATIONS_DUPLICATED))
                    .andExpect(jsonPath("$.params.languages").value("en"));
        }

        @Test
        void createRole_shouldReturnBadRequestWithTheUnknownPermissions_whenAPermissionIsNotInTheCatalog() throws Exception {
            RoleCreateRequestDTO request = createRequest();
            when(roleService.createRole(request)).thenThrow(new UnknownPermissionException(Set.of("REMOVED")));

            perform(json(post(ROLES), request))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errorCode").value(CoreExceptionCodes.Model.Role.UNKNOWN_PERMISSION))
                    .andExpect(jsonPath("$.params.permissions").value("REMOVED"));
        }

        @Test
        void createRole_shouldReturnConflictWithNameAndLanguage_whenNameIsTaken() throws Exception {
            RoleCreateRequestDTO request = createRequest();
            when(roleService.createRole(request)).thenThrow(new RoleAlreadyExistsException(ROLE_NAME, Language.EN));

            perform(json(post(ROLES), request))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.errorCode").value(CoreExceptionCodes.Model.Role.ALREADY_EXISTS))
                    .andExpect(jsonPath("$.params.name").value(ROLE_NAME))
                    .andExpect(jsonPath("$.params.language").value("en"));
        }
    }

    @Nested
    class UpdateRole {

        @Test
        void updateRole_shouldReturnOkWithTheRole_whenRequestIsValid() throws Exception {
            RoleUpdateRequestDTO request = updateRequest();
            when(roleService.updateRole(ROLE_ID, request)).thenReturn(response());

            perform(json(put(ROLE, ROLE_ID), request))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(ROLE_ID));

            verify(roleService).updateRole(ROLE_ID, request);
        }

        @Test
        void updateRole_shouldReturnBadRequestWithInvalidFields_whenTranslationsAreMissing() throws Exception {
            perform(put(ROLE, ROLE_ID).contentType(MediaType.APPLICATION_JSON).content("{\"permissions\": [\"USERS\"]}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath(FIELDS).value("translations"));

            verifyNoInteractions(roleService);
        }

        @Test
        void updateRole_shouldReturnBadRequestWithInvalidFields_whenTranslationsAreEmpty() throws Exception {
            perform(json(put(ROLE, ROLE_ID), updateRequest().translations(new ArrayList<>())))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath(FIELDS).value("translations"));

            verifyNoInteractions(roleService);
        }

        @Test
        void updateRole_shouldReturnBadRequestWithInvalidFields_whenPermissionsAreMissing() throws Exception {
            perform(json(put(ROLE, ROLE_ID), updateRequest().permissions(null)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath(FIELDS).value("permissions"));

            verifyNoInteractions(roleService);
        }

        @Test
        void updateRole_shouldReturnBadRequestWithInvalidFields_whenPermissionsAreEmpty() throws Exception {
            perform(json(put(ROLE, ROLE_ID), updateRequest().permissions(Set.of())))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath(FIELDS).value("permissions"));

            verifyNoInteractions(roleService);
        }

        @Test
        void updateRole_shouldReturnBadRequestWithInvalidFields_whenATranslatedNameIsBlank() throws Exception {
            RoleUpdateRequestDTO request = updateRequest().translations(new ArrayList<>(List.of(translation(LanguageDTO.EN, " "))));

            perform(json(put(ROLE, ROLE_ID), request))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath(FIELDS).value("translations[0].name"));

            verifyNoInteractions(roleService);
        }

        @Test
        void updateRole_shouldReturnConflict_whenRoleIsASystemRole() throws Exception {
            RoleUpdateRequestDTO request = updateRequest();
            when(roleService.updateRole(ROLE_ID, request)).thenThrow(new SystemRoleNotEditableException("ADMIN"));

            perform(json(put(ROLE, ROLE_ID), request))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.errorCode").value(CoreExceptionCodes.Model.Role.SYSTEM_NOT_EDITABLE))
                    .andExpect(jsonPath("$.params").isEmpty());
        }

        @Test
        void updateRole_shouldReturnNotFound_whenRoleDoesNotExist() throws Exception {
            RoleUpdateRequestDTO request = updateRequest();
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
        void deleteRoleByUuid_shouldReturnConflict_whenRoleIsInUse() throws Exception {
            doThrow(new RoleInUseException(ROLE_ID)).when(roleService).deleteRole(ROLE_ID);

            perform(delete(ROLE, ROLE_ID))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.errorCode").value(CoreExceptionCodes.Model.Role.IN_USE))
                    .andExpect(jsonPath("$.params").isEmpty());
        }

        @Test
        void deleteRoleByUuid_shouldReturnConflict_whenRoleIsASystemRole() throws Exception {
            doThrow(new SystemRoleNotEditableException("ADMIN")).when(roleService).deleteRole(ROLE_ID);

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
                .namespace(NAMESPACE)
                .translations(List.of(translation(LanguageDTO.EN, ROLE_NAME)))
                .system(false)
                .permissions(new LinkedHashSet<>(List.of(USERS_PERMISSION)))
                .userCount(3L);
    }

    private static RoleCreateRequestDTO createRequest() {
        return createRequest(defaultTranslations());
    }

    private static RoleCreateRequestDTO createRequest(RoleTranslationDTO... translations) {
        return new RoleCreateRequestDTO()
                .namespace(NAMESPACE)
                .translations(new ArrayList<>(List.of(translations)))
                .permissions(new LinkedHashSet<>(List.of(USERS_PERMISSION)));
    }

    private static RoleUpdateRequestDTO updateRequest() {
        return new RoleUpdateRequestDTO()
                .translations(new ArrayList<>(List.of(defaultTranslations())))
                .permissions(new LinkedHashSet<>(List.of(USERS_PERMISSION)));
    }

    private static RoleTranslationDTO[] defaultTranslations() {
        return new RoleTranslationDTO[]{translation(LanguageDTO.EN, ROLE_NAME), translation(LanguageDTO.IT, "Operatori")};
    }

    private static RoleTranslationDTO translation(LanguageDTO language, String name) {
        return new RoleTranslationDTO().language(language).name(name).description("Day to day " + name);
    }

    private ResultActions perform(MockHttpServletRequestBuilder request) throws Exception {
        return performWithPermissions(request, CorePermissions.ROLE_MANAGEMENT);
    }
}
