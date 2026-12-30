package com.marcoaga02.modularhub.modules.taskdule.api.controller;

import com.marcoaga02.modularhub.config.BaseControllerTest;
import com.marcoaga02.modularhub.core.api.exception.CoreExceptionCodes;
import com.marcoaga02.modularhub.core.api.exception.GlobalExceptionHandler;
import com.marcoaga02.modularhub.core.util.constant.PaginationHeaders;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.JoinableProjectResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.ProjectCreateRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.ProjectCriteriaDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.ProjectPermissionDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.ProjectResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.ProjectRoleSummaryDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.ProjectUpdateRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.TaskduleExceptionCodes;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.project.ProjectAlreadyExistsException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.project.ProjectNotFoundException;
import com.marcoaga02.modularhub.modules.taskdule.domain.service.ProjectService;
import com.marcoaga02.modularhub.modules.taskdule.security.ProjectPermissions;
import com.marcoaga02.modularhub.modules.taskdule.util.constant.TaskdulePermissions;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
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
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Set;

import static org.hamcrest.Matchers.contains;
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

@WebMvcTest(ProjectController.class)
@Import(ProjectPermissions.class)
class ProjectControllerTest extends BaseControllerTest {

    private static final String PROJECT_ID = "project-id";
    private static final String PROJECTS = "/taskdule/projects";
    private static final String PROJECT = "/taskdule/projects/{projectUuid}";
    private static final String FIELDS = "$.params." + GlobalExceptionHandler.FIELDS_PARAM;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private ProjectService projectService;

    @Nested
    class GetAllProjects {

        @Test
        void getAllProjects_shouldPassTextAndPaginationToServiceAndReturnPaginationHeaders() throws Exception {
            Pageable pageable = PageRequest.of(1, 2, Sort.by("name").descending());
            Page<ProjectResponseDTO> page = new PageImpl<>(List.of(project()), pageable, 3);
            when(projectService.getAllProjects(new ProjectCriteriaDTO("alpha"), pageable)).thenReturn(page);

            performWithPermissions(get(PROJECTS)
                            .param("text", "alpha")
                            .param("page", "1")
                            .param("size", "2")
                            .param("sort", "name,desc"), TaskdulePermissions.PROJECT_READ)
                    .andExpect(status().isOk())
                    .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                    .andExpect(jsonPath("$.length()").value(1))
                    .andExpect(jsonPath("$[0].id").value(PROJECT_ID))
                    .andExpect(header().string(PaginationHeaders.TOTAL_COUNT, "3"))
                    .andExpect(header().string(PaginationHeaders.TOTAL_PAGES, "2"))
                    .andExpect(header().string(PaginationHeaders.CURRENT_PAGE, "1"))
                    .andExpect(header().string(PaginationHeaders.PAGE_SIZE, "2"));

            verify(projectService).getAllProjects(new ProjectCriteriaDTO("alpha"), pageable);
        }

        @Test
        void getAllProjects_shouldUseDefaultPaginationAndNoText_whenNoParameterIsGiven() throws Exception {
            when(projectService.getAllProjects(any(), any())).thenReturn(Page.empty());

            performWithPermissions(get(PROJECTS), TaskdulePermissions.PROJECT_READ)
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(0));

            verify(projectService).getAllProjects(eq(new ProjectCriteriaDTO(null)), eq(PageRequest.of(0, 20)));
        }
    }

    @Nested
    class GetJoinableProjects {

        @Test
        void getJoinableProjects_shouldPassTextAndPaginationToServiceAndReturnPaginationHeaders() throws Exception {
            Pageable pageable = PageRequest.of(1, 2, Sort.by("name"));
            when(projectService.getJoinableProjects(new ProjectCriteriaDTO("alpha"), pageable)).thenReturn(
                    new PageImpl<>(List.of(new JoinableProjectResponseDTO().id(PROJECT_ID).name("Alpha")),
                            pageable, 3));

            performWithPermissions(get("/taskdule/joinable-projects")
                            .param("text", "alpha")
                            .param("page", "1")
                            .param("size", "2")
                            .param("sort", "name"), TaskdulePermissions.PROJECT_JOIN_ALL)
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(1))
                    .andExpect(jsonPath("$[0].id").value(PROJECT_ID))
                    .andExpect(jsonPath("$[0].name").value("Alpha"))
                    .andExpect(header().string(PaginationHeaders.TOTAL_COUNT, "3"));
        }
    }

    @Nested
    class GetProjectByUuid {

        @Test
        void getProjectByUuid_shouldReturnTheProject_whenProjectExists() throws Exception {
            when(projectService.getProject(PROJECT_ID)).thenReturn(project());

            performWithPermissions(get(PROJECT, PROJECT_ID), TaskdulePermissions.PROJECT_READ)
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(PROJECT_ID))
                    .andExpect(jsonPath("$.name").value("Alpha"))
                    .andExpect(jsonPath("$.code").value("ALPHA"))
                    .andExpect(jsonPath("$.role.system").value(true))
                    .andExpect(jsonPath("$.permissions", contains("TASK_CREATE")));

            verify(projectService).getProject(PROJECT_ID);
        }

        @Test
        void getProjectByUuid_shouldReturnNotFound_whenProjectDoesNotExist() throws Exception {
            when(projectService.getProject(PROJECT_ID)).thenThrow(new ProjectNotFoundException(PROJECT_ID));

            performWithPermissions(get(PROJECT, PROJECT_ID), TaskdulePermissions.PROJECT_READ)
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.errorCode").value(TaskduleExceptionCodes.Model.Project.NOT_FOUND));
        }
    }

    @Nested
    class CreateProject {

        @Test
        void createProject_shouldReturnCreatedWithProject_whenRequestIsValid() throws Exception {
            ProjectCreateRequestDTO request = createRequest();
            when(projectService.createProject(request)).thenReturn(project());

            performWithPermissions(json(post(PROJECTS), request), TaskdulePermissions.PROJECT_CREATE)
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.id").value(PROJECT_ID))
                    .andExpect(jsonPath("$.code").value("ALPHA"));

            verify(projectService).createProject(request);
        }

        @ParameterizedTest
        @ValueSource(strings = {"AB", "WEB_2", "A1", "ABCDEFGHIJ"})
        void createProject_shouldReturnCreated_whenCodeMatchesThePattern(String code) throws Exception {
            ProjectCreateRequestDTO request = createRequest().code(code);
            when(projectService.createProject(request)).thenReturn(project());

            performWithPermissions(json(post(PROJECTS), request), TaskdulePermissions.PROJECT_CREATE)
                    .andExpect(status().isCreated());

            verify(projectService).createProject(request);
        }

        @Test
        void createProject_shouldReturnBadRequestWithInvalidFields_whenNameIsBlankAndCodeIsMissing() throws Exception {
            performWithPermissions(json(post(PROJECTS), createRequest().name(" ").code(null)),
                    TaskdulePermissions.PROJECT_CREATE)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errorCode").value(CoreExceptionCodes.Validation.INVALID_FIELDS))
                    .andExpect(jsonPath(FIELDS, containsInAnyOrder("name", "code")));

            verifyNoInteractions(projectService);
        }

        @ParameterizedTest
        @ValueSource(strings = {"A", "1AB", "_AB", "AB-1", "AB.C", "alpha", "ABCDEFGHIJK", "AB C"})
        void createProject_shouldReturnBadRequestWithInvalidFields_whenCodeDoesNotMatchThePattern(String code)
                throws Exception {
            performWithPermissions(json(post(PROJECTS), createRequest().code(code)), TaskdulePermissions.PROJECT_CREATE)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath(FIELDS).value("code"));

            verifyNoInteractions(projectService);
        }

        @Test
        void createProject_shouldReturnBadRequestWithInvalidFields_whenTextsAreTooLong() throws Exception {
            performWithPermissions(json(post(PROJECTS), createRequest().name("N".repeat(101)).description("D".repeat(501))),
                    TaskdulePermissions.PROJECT_CREATE)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath(FIELDS, containsInAnyOrder("name", "description")));

            verifyNoInteractions(projectService);
        }

        @Test
        void createProject_shouldAcceptTextsAtTheMaximumLength() throws Exception {
            ProjectCreateRequestDTO request = createRequest().name("N".repeat(100)).description("D".repeat(500));
            when(projectService.createProject(request)).thenReturn(project());

            performWithPermissions(json(post(PROJECTS), request), TaskdulePermissions.PROJECT_CREATE)
                    .andExpect(status().isCreated());

            verify(projectService).createProject(request);
        }

        @Test
        void createProject_shouldReturnConflictWithValue_whenCodeIsTaken() throws Exception {
            when(projectService.createProject(any())).thenThrow(ProjectAlreadyExistsException.code("ALPHA"));

            performWithPermissions(json(post(PROJECTS), createRequest()), TaskdulePermissions.PROJECT_CREATE)
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.errorCode").value(TaskduleExceptionCodes.Model.Project.ALREADY_EXISTS_CODE))
                    .andExpect(jsonPath("$.params.value").value("ALPHA"));
        }
    }

    @Nested
    class UpdateProject {

        @Test
        void updateProject_shouldReturnOkWithProject_whenRequestIsValid() throws Exception {
            ProjectUpdateRequestDTO request = updateRequest();
            when(projectService.updateProject(PROJECT_ID, request)).thenReturn(project());

            performWithPermissions(json(put(PROJECT, PROJECT_ID), request), TaskdulePermissions.PROJECT_READ)
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(PROJECT_ID));

            verify(projectService).updateProject(PROJECT_ID, request);
        }

        @Test
        void updateProject_shouldReturnBadRequestWithInvalidFields_whenNameIsBlank() throws Exception {
            performWithPermissions(json(put(PROJECT, PROJECT_ID), updateRequest().name(" ")),
                    TaskdulePermissions.PROJECT_READ)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errorCode").value(CoreExceptionCodes.Validation.INVALID_FIELDS))
                    .andExpect(jsonPath(FIELDS).value("name"));

            verifyNoInteractions(projectService);
        }

        @Test
        void updateProject_shouldReturnBadRequestWithInvalidFields_whenTextsAreTooLong() throws Exception {
            performWithPermissions(json(put(PROJECT, PROJECT_ID), updateRequest().name("N".repeat(101)).description("D".repeat(501))),
                    TaskdulePermissions.PROJECT_READ)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath(FIELDS, containsInAnyOrder("name", "description")));

            verifyNoInteractions(projectService);
        }

        @Test
        void updateProject_shouldAcceptTextsAtTheMaximumLength() throws Exception {
            ProjectUpdateRequestDTO request = updateRequest().name("N".repeat(100)).description("D".repeat(500));
            when(projectService.updateProject(PROJECT_ID, request)).thenReturn(project());

            performWithPermissions(json(put(PROJECT, PROJECT_ID), request), TaskdulePermissions.PROJECT_READ)
                    .andExpect(status().isOk());

            verify(projectService).updateProject(PROJECT_ID, request);
        }

        @Test
        void updateProject_shouldReturnNotFound_whenProjectDoesNotExist() throws Exception {
            when(projectService.updateProject(eq(PROJECT_ID), any())).thenThrow(new ProjectNotFoundException(PROJECT_ID));

            performWithPermissions(json(put(PROJECT, PROJECT_ID), updateRequest()), TaskdulePermissions.PROJECT_READ)
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.errorCode").value(TaskduleExceptionCodes.Model.Project.NOT_FOUND));
        }

        @Test
        void updateProject_shouldReturnConflictWithValue_whenNameIsTaken() throws Exception {
            when(projectService.updateProject(eq(PROJECT_ID), any())).thenThrow(ProjectAlreadyExistsException.name("Alpha"));

            performWithPermissions(json(put(PROJECT, PROJECT_ID), updateRequest()), TaskdulePermissions.PROJECT_READ)
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.errorCode").value(TaskduleExceptionCodes.Model.Project.ALREADY_EXISTS_NAME))
                    .andExpect(jsonPath("$.params.value").value("Alpha"));
        }
    }

    @Nested
    class DeleteProjectByUuid {

        @Test
        void deleteProjectByUuid_shouldReturnNoContent_whenProjectIsDeleted() throws Exception {
            performWithPermissions(delete(PROJECT, PROJECT_ID), TaskdulePermissions.PROJECT_READ)
                    .andExpect(status().isNoContent());

            verify(projectService).deleteProject(PROJECT_ID);
        }

        @Test
        void deleteProjectByUuid_shouldReturnNotFound_whenProjectDoesNotExist() throws Exception {
            doThrow(new ProjectNotFoundException(PROJECT_ID)).when(projectService).deleteProject(PROJECT_ID);

            performWithPermissions(delete(PROJECT, PROJECT_ID), TaskdulePermissions.PROJECT_READ)
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.errorCode").value(TaskduleExceptionCodes.Model.Project.NOT_FOUND));
        }
    }

    private MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, Object body) {
        return request.contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(body));
    }

    private static ProjectResponseDTO project() {
        return new ProjectResponseDTO().id(PROJECT_ID).name("Alpha").code("ALPHA")
                .role(new ProjectRoleSummaryDTO().system(true)).permissions(Set.of(ProjectPermissionDTO.TASK_CREATE));
    }

    private static ProjectCreateRequestDTO createRequest() {
        return new ProjectCreateRequestDTO().name("Alpha").description("First project").code("ALPHA");
    }

    private static ProjectUpdateRequestDTO updateRequest() {
        return new ProjectUpdateRequestDTO().name("Alpha").description("First project");
    }
}
