package com.marcoaga02.modularhub.modules.usermanagement.api.controller;

import com.marcoaga02.modularhub.config.BaseControllerTest;
import com.marcoaga02.modularhub.core.api.dto.GenderDTO;
import com.marcoaga02.modularhub.core.api.dto.LanguageDTO;
import com.marcoaga02.modularhub.core.api.dto.RoleSummaryDTO;
import com.marcoaga02.modularhub.core.api.dto.RoleTranslationDTO;
import com.marcoaga02.modularhub.core.api.exception.CoreExceptionCodes;
import com.marcoaga02.modularhub.core.api.exception.GlobalExceptionHandler;
import com.marcoaga02.modularhub.core.api.exception.account.SelfDeletionException;
import com.marcoaga02.modularhub.core.domain.service.RoleService;
import com.marcoaga02.modularhub.core.util.constant.PaginationHeaders;
import com.marcoaga02.modularhub.modules.usermanagement.api.dto.UserCreateRequestDTO;
import com.marcoaga02.modularhub.modules.usermanagement.api.dto.UserCriteriaDTO;
import com.marcoaga02.modularhub.modules.usermanagement.api.dto.UserResponseDTO;
import com.marcoaga02.modularhub.modules.usermanagement.api.dto.UserRolesUpdateRequestDTO;
import com.marcoaga02.modularhub.modules.usermanagement.api.dto.UserUpdateRequestDTO;
import com.marcoaga02.modularhub.modules.usermanagement.api.exception.UserManagementExceptionCodes;
import com.marcoaga02.modularhub.modules.usermanagement.api.exception.user.LastAdminException;
import com.marcoaga02.modularhub.modules.usermanagement.api.exception.user.UserAlreadyExistsException;
import com.marcoaga02.modularhub.modules.usermanagement.api.exception.user.UserNotFoundException;
import com.marcoaga02.modularhub.modules.usermanagement.domain.service.UserService;
import com.marcoaga02.modularhub.modules.usermanagement.security.UserPermissions;
import com.marcoaga02.modularhub.modules.usermanagement.util.constant.UserManagementPermissions;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Set;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UserController.class)
@Import(UserPermissions.class)
class UserControllerTest extends BaseControllerTest {

    private static final String USER_ID = "user-id";
    private static final String USERS = "/user-management/users";
    private static final String USER = "/user-management/users/{uuid}";
    private static final String USER_ROLES = "/user-management/users/{uuid}/roles";
    private static final String FIELDS = "$.params." + GlobalExceptionHandler.FIELDS_PARAM;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private RoleService roleService;

    @Nested
    class GetAllUsers {

        @Test
        void getAllUsers_shouldPassTextAndPaginationToServiceAndReturnPaginationHeaders() throws Exception {
            Pageable pageable = PageRequest.of(1, 2, Sort.by("lastname").descending());
            Page<UserResponseDTO> page = new PageImpl<>(List.of(user()), pageable, 3);
            when(userService.getAllUsers(new UserCriteriaDTO("mario"), pageable)).thenReturn(page);

            perform(UserManagementPermissions.USER_READ, get(USERS)
                            .param("text", "mario")
                            .param("page", "1")
                            .param("size", "2")
                            .param("sort", "lastname,desc"))
                    .andExpect(status().isOk())
                    .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                    .andExpect(jsonPath("$.length()").value(1))
                    .andExpect(jsonPath("$[0].id").value(USER_ID))
                    .andExpect(header().string(PaginationHeaders.TOTAL_COUNT, "3"))
                    .andExpect(header().string(PaginationHeaders.TOTAL_PAGES, "2"))
                    .andExpect(header().string(PaginationHeaders.CURRENT_PAGE, "1"))
                    .andExpect(header().string(PaginationHeaders.PAGE_SIZE, "2"));

            verify(userService).getAllUsers(new UserCriteriaDTO("mario"), pageable);
        }

        @Test
        void getAllUsers_shouldUseDefaultPaginationAndNoText_whenNoParameterIsGiven() throws Exception {
            when(userService.getAllUsers(any(), any())).thenReturn(Page.empty());

            perform(UserManagementPermissions.USER_READ, get(USERS))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(0));

            verify(userService).getAllUsers(eq(new UserCriteriaDTO(null)), eq(PageRequest.of(0, 20)));
        }
    }

    @Nested
    class GetUserByUuid {

        @Test
        void getUserByUuid_shouldReturnOkWithUser_whenUserExists() throws Exception {
            when(userService.getUserByUuid(USER_ID)).thenReturn(user());

            perform(UserManagementPermissions.USER_READ, get(USER, USER_ID))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(USER_ID))
                    .andExpect(jsonPath("$.username").value("mario.rossi"));

            verify(userService).getUserByUuid(USER_ID);
        }

        @Test
        void getUserByUuid_shouldReturnNotFound_whenUserDoesNotExist() throws Exception {
            when(userService.getUserByUuid(USER_ID)).thenThrow(new UserNotFoundException(USER_ID));

            perform(UserManagementPermissions.USER_READ, get(USER, USER_ID))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.errorCode").value(UserManagementExceptionCodes.Model.User.NOT_FOUND));
        }
    }

    @Nested
    class CreateUser {

        @Test
        void createUser_shouldReturnCreatedWithUser_whenRequestIsValid() throws Exception {
            UserCreateRequestDTO request = createRequest();
            when(userService.createUser(request)).thenReturn(user());

            perform(UserManagementPermissions.USER_CREATE, json(post(USERS), request))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.id").value(USER_ID));

            verify(userService).createUser(request);
        }

        @Test
        void createUser_shouldReturnBadRequestWithInvalidFields_whenEmailIsMalformed() throws Exception {
            perform(UserManagementPermissions.USER_CREATE, json(post(USERS), createRequest().email("not-an-email")))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath(FIELDS).value("email"));

            verifyNoInteractions(userService);
        }

        @Test
        void createUser_shouldReturnBadRequestWithInvalidFields_whenRequiredTextsAreBlank() throws Exception {
            UserCreateRequestDTO request = createRequest()
                    .firstname(" ")
                    .lastname(" ")
                    .taxIdNumber(" ")
                    .email("")
                    .username("")
                    .password(" ");

            perform(UserManagementPermissions.USER_CREATE, json(post(USERS), request))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errorCode").value(CoreExceptionCodes.Validation.INVALID_FIELDS))
                    .andExpect(jsonPath(FIELDS, containsInAnyOrder(
                            "firstname", "lastname", "taxIdNumber", "email", "username", "password")));

            verifyNoInteractions(userService);
        }

        @Test
        void createUser_shouldReturnBadRequestWithInvalidFields_whenTextsAreTooLong() throws Exception {
            UserCreateRequestDTO request = createRequest()
                    .firstname("a".repeat(256))
                    .lastname("a".repeat(256))
                    .mobileNumber("1".repeat(21))
                    .taxIdNumber("A".repeat(17))
                    .username("a".repeat(256));

            perform(UserManagementPermissions.USER_CREATE, json(post(USERS), request))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath(FIELDS, containsInAnyOrder(
                            "firstname", "lastname", "mobileNumber", "taxIdNumber", "username")));

            verifyNoInteractions(userService);
        }

        @Test
        void createUser_shouldReturnBadRequestWithInvalidFields_whenRequiredValuesAreMissing() throws Exception {
            perform(UserManagementPermissions.USER_CREATE,
                    json(post(USERS), createRequest().gender(null).language(null).enabled(null)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errorCode").value(CoreExceptionCodes.Validation.INVALID_FIELDS))
                    .andExpect(jsonPath(FIELDS, containsInAnyOrder("gender", "language", "enabled")));

            verifyNoInteractions(userService);
        }

        @Test
        void createUser_shouldReturnBadRequest_whenLanguageIsNotSupported() throws Exception {
            String body = objectMapper.writeValueAsString(createRequest()).replace("\"en\"", "\"fr\"");

            perform(UserManagementPermissions.USER_CREATE, post(USERS).contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errorCode").value(CoreExceptionCodes.Validation.INVALID_REQUEST));

            verifyNoInteractions(userService);
        }

        @Test
        void createUser_shouldReturnBadRequest_whenBodyIsMalformed() throws Exception {
            perform(UserManagementPermissions.USER_CREATE, post(USERS).contentType(MediaType.APPLICATION_JSON).content("{"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errorCode").value(CoreExceptionCodes.Validation.INVALID_REQUEST));

            verifyNoInteractions(userService);
        }

        @Test
        void createUser_shouldReturnConflictWithValue_whenUserAlreadyExists() throws Exception {
            UserCreateRequestDTO request = createRequest();
            when(userService.createUser(request)).thenThrow(UserAlreadyExistsException.username("mario.rossi"));

            perform(UserManagementPermissions.USER_CREATE, json(post(USERS), request))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.errorCode")
                            .value(UserManagementExceptionCodes.Model.User.ALREADY_EXISTS_USERNAME))
                    .andExpect(jsonPath("$.params.value").value("mario.rossi"));
        }
    }

    @Nested
    class UpdateUser {

        @Test
        void updateUser_shouldReturnOkWithUser_whenRequestIsValid() throws Exception {
            UserUpdateRequestDTO request = updateRequest();
            when(userService.updateUser(USER_ID, request)).thenReturn(user());

            perform(UserManagementPermissions.USER_UPDATE, json(put(USER, USER_ID), request))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(USER_ID));

            verify(userService).updateUser(USER_ID, request);
        }

        @Test
        void updateUser_shouldReturnBadRequestWithInvalidFields_whenRequiredFieldsAreMissing() throws Exception {
            perform(UserManagementPermissions.USER_UPDATE, json(put(USER, USER_ID), new UserUpdateRequestDTO()))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errorCode").value(CoreExceptionCodes.Validation.INVALID_FIELDS))
                    .andExpect(jsonPath(FIELDS, containsInAnyOrder(
                            "firstname", "lastname", "gender", "language", "taxIdNumber", "email", "username", "enabled")));

            verifyNoInteractions(userService);
        }

        @Test
        void updateUser_shouldReturnBadRequestWithInvalidFields_whenRequiredTextsAreBlank() throws Exception {
            UserUpdateRequestDTO request = updateRequest()
                    .firstname(" ")
                    .lastname(" ")
                    .taxIdNumber(" ")
                    .email("")
                    .username("");

            perform(UserManagementPermissions.USER_UPDATE, json(put(USER, USER_ID), request))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath(FIELDS, containsInAnyOrder(
                            "firstname", "lastname", "taxIdNumber", "email", "username")));

            verifyNoInteractions(userService);
        }

        @Test
        void updateUser_shouldReturnBadRequestWithInvalidFields_whenTextsAreTooLong() throws Exception {
            UserUpdateRequestDTO request = updateRequest()
                    .firstname("a".repeat(256))
                    .lastname("a".repeat(256))
                    .mobileNumber("1".repeat(21))
                    .taxIdNumber("A".repeat(17))
                    .username("a".repeat(256));

            perform(UserManagementPermissions.USER_UPDATE, json(put(USER, USER_ID), request))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath(FIELDS, containsInAnyOrder(
                            "firstname", "lastname", "mobileNumber", "taxIdNumber", "username")));

            verifyNoInteractions(userService);
        }

        @Test
        void updateUser_shouldReturnBadRequestWithInvalidFields_whenEmailIsMalformed() throws Exception {
            perform(UserManagementPermissions.USER_UPDATE, json(put(USER, USER_ID), updateRequest().email("not-an-email")))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath(FIELDS).value("email"));

            verifyNoInteractions(userService);
        }

        @Test
        void updateUser_shouldReturnNotFound_whenUserDoesNotExist() throws Exception {
            UserUpdateRequestDTO request = updateRequest();
            when(userService.updateUser(USER_ID, request)).thenThrow(new UserNotFoundException(USER_ID));

            perform(UserManagementPermissions.USER_UPDATE, json(put(USER, USER_ID), request))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.errorCode").value(UserManagementExceptionCodes.Model.User.NOT_FOUND));
        }

        @Test
        void updateUser_shouldReturnConflictWithValue_whenEmailBelongsToAnotherUser() throws Exception {
            UserUpdateRequestDTO request = updateRequest();
            when(userService.updateUser(USER_ID, request))
                    .thenThrow(UserAlreadyExistsException.email("mario@test.com"));

            perform(UserManagementPermissions.USER_UPDATE, json(put(USER, USER_ID), request))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.errorCode")
                            .value(UserManagementExceptionCodes.Model.User.ALREADY_EXISTS_EMAIL))
                    .andExpect(jsonPath("$.params.value").value("mario@test.com"));
        }
    }

    @Nested
    class DeleteUserByUuid {

        @Test
        void deleteUserByUuid_shouldReturnNoContent_whenUserIsDeleted() throws Exception {
            perform(UserManagementPermissions.USER_DELETE, delete(USER, USER_ID))
                    .andExpect(status().isNoContent());

            verify(userService).deleteUser(USER_ID);
        }

        @Test
        void deleteUserByUuid_shouldReturnNotFound_whenUserDoesNotExist() throws Exception {
            doThrow(new UserNotFoundException(USER_ID)).when(userService).deleteUser(USER_ID);

            perform(UserManagementPermissions.USER_DELETE, delete(USER, USER_ID))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.errorCode").value(UserManagementExceptionCodes.Model.User.NOT_FOUND));
        }

        @Test
        void deleteUserByUuid_shouldReturnForbidden_whenUserDeletesItself() throws Exception {
            doThrow(new SelfDeletionException("identity-id")).when(userService).deleteUser(USER_ID);

            perform(UserManagementPermissions.USER_DELETE, delete(USER, USER_ID))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.errorCode").value(CoreExceptionCodes.Model.Account.SELF_DELETION));
        }
    }

    @Nested
    class UpdateUserRoles {

        @Test
        void updateUserRoles_shouldReturnOkWithUser_whenRequestIsValid() throws Exception {
            UserRolesUpdateRequestDTO request = rolesRequest();
            when(userService.updateUserRoles(USER_ID, request)).thenReturn(user());

            perform(UserManagementPermissions.USER_ROLE_ASSIGNMENT, json(put(USER_ROLES, USER_ID), request))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(USER_ID));

            verify(userService).updateUserRoles(USER_ID, request);
        }

        @Test
        void updateUserRoles_shouldReturnBadRequestWithInvalidFields_whenRoleIdsAreMissing() throws Exception {
            perform(UserManagementPermissions.USER_ROLE_ASSIGNMENT,
                    json(put(USER_ROLES, USER_ID), new UserRolesUpdateRequestDTO().roleIds(null)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errorCode").value(CoreExceptionCodes.Validation.INVALID_FIELDS))
                    .andExpect(jsonPath(FIELDS, containsInAnyOrder("roleIds")));

            verifyNoInteractions(userService);
        }

        @Test
        void updateUserRoles_shouldReturnForbidden_whenItWouldLeaveNoActiveAdmin() throws Exception {
            UserRolesUpdateRequestDTO request = rolesRequest();
            when(userService.updateUserRoles(USER_ID, request)).thenThrow(new LastAdminException(USER_ID));

            perform(UserManagementPermissions.USER_ROLE_ASSIGNMENT, json(put(USER_ROLES, USER_ID), request))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.errorCode").value(UserManagementExceptionCodes.Model.User.LAST_ADMIN));
        }
    }

    @Nested
    class GetAssignableRoles {

        @Test
        void getAssignableRoles_shouldReturnOkWithTheRoleSummaries() throws Exception {
            when(roleService.getAssignableRoles()).thenReturn(List.of(
                    new RoleSummaryDTO().id("admin-id").admin(true).system(true),
                    new RoleSummaryDTO().id("custom-id").system(false)
                            .translations(List.of(new RoleTranslationDTO().language(LanguageDTO.EN).name("Operators")))));

            perform(UserManagementPermissions.USER_ROLE_ASSIGNMENT, get(USERS + "/assignable-roles"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(2))
                    .andExpect(jsonPath("$[0].id").value("admin-id"))
                    .andExpect(jsonPath("$[0].admin").value(true))
                    .andExpect(jsonPath("$[0].system").value(true))
                    .andExpect(jsonPath("$[1].translations[0].name").value("Operators"))
                    .andExpect(jsonPath("$[1].permissions").doesNotExist());

            verify(roleService).getAssignableRoles();
            verifyNoInteractions(userService);
        }
    }

    @Nested
    class ResetPassword {

        @Test
        void resetPassword_shouldReturnNoContent_whenEmailIsSent() throws Exception {
            perform(UserManagementPermissions.USER_PASSWORD_RESET, post(USER + "/reset-password", USER_ID))
                    .andExpect(status().isNoContent());

            verify(userService).resetPassword(USER_ID);
        }

        @Test
        void resetPassword_shouldReturnNotFound_whenUserDoesNotExist() throws Exception {
            doThrow(new UserNotFoundException(USER_ID)).when(userService).resetPassword(USER_ID);

            perform(UserManagementPermissions.USER_PASSWORD_RESET, post(USER + "/reset-password", USER_ID))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.errorCode").value(UserManagementExceptionCodes.Model.User.NOT_FOUND));
        }
    }

    private MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, Object body) {
        return request.contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(body));
    }

    private static UserResponseDTO user() {
        return new UserResponseDTO().id(USER_ID).username("mario.rossi");
    }

    private static UserRolesUpdateRequestDTO rolesRequest() {
        return new UserRolesUpdateRequestDTO().roleIds(Set.of("role-id"));
    }

    private static UserCreateRequestDTO createRequest() {
        return new UserCreateRequestDTO()
                .firstname("Mario")
                .lastname("Rossi")
                .gender(GenderDTO.M)
                .language(LanguageDTO.EN)
                .taxIdNumber("TAX")
                .email("mario@test.com")
                .username("mario.rossi")
                .password("password")
                .enabled(true);
    }

    private static UserUpdateRequestDTO updateRequest() {
        return new UserUpdateRequestDTO()
                .firstname("Mario")
                .lastname("Rossi")
                .gender(GenderDTO.M)
                .language(LanguageDTO.EN)
                .taxIdNumber("TAX")
                .email("mario@test.com")
                .username("mario.rossi")
                .enabled(true);
    }

    private ResultActions perform(String permission, MockHttpServletRequestBuilder request) throws Exception {
        return performWithPermissions(request, permission);
    }
}
