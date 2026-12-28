package com.marcoaga02.modularhub.modules.taskdule.api.controller;

import com.marcoaga02.modularhub.config.BaseControllerTest;
import com.marcoaga02.modularhub.core.api.exception.CoreExceptionCodes;
import com.marcoaga02.modularhub.core.api.exception.GlobalExceptionHandler;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskAssigneeResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskCreateRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskCriteriaDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskListResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskPriorityDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskStateResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.TaskduleExceptionCodes;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.project.ProjectNotFoundException;
import com.marcoaga02.modularhub.modules.taskdule.domain.service.TaskService;
import com.marcoaga02.modularhub.modules.taskdule.security.ProjectPermissions;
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

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TaskController.class)
@Import(ProjectPermissions.class)
class TaskControllerTest extends BaseControllerTest {

    private static final String PROJECT_ID = "project-id";
    private static final String TASK_ID = "task-id";
    private static final String STATE_ID = "state-id";
    private static final String USER_ID = "user-id";
    private static final String TASKS = "/taskdule/projects/{uuid}/tasks";
    private static final String FIELDS = "$.params." + GlobalExceptionHandler.FIELDS_PARAM;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private TaskService taskService;

    @Nested
    class GetProjectTasks {

        @Test
        void getProjectTasks_shouldReturnTheTasksOfTheProject() throws Exception {
            when(taskService.getTasks(PROJECT_ID, new TaskCriteriaDTO()))
                    .thenReturn(new TaskListResponseDTO().total(12L).addTasksItem(task()));

            performWithPermissions(get(TASKS, PROJECT_ID), TaskdulePermissions.PROJECT_READ)
                    .andExpect(status().isOk())
                    .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                    .andExpect(jsonPath("$.tasks.length()").value(1))
                    .andExpect(jsonPath("$.total").value(12))
                    .andExpect(jsonPath("$.tasks[0].id").value(TASK_ID))
                    .andExpect(jsonPath("$.tasks[0].key").value("ALPHA-1"))
                    .andExpect(jsonPath("$.tasks[0].name").value("Login page"))
                    .andExpect(jsonPath("$.tasks[0].priority").value("MEDIUM"))
                    .andExpect(jsonPath("$.tasks[0].state.id").value(STATE_ID))
                    .andExpect(jsonPath("$.tasks[0].state.name").value("To Do"))
                    .andExpect(jsonPath("$.tasks[0].assignee.userId").value(USER_ID))
                    .andExpect(jsonPath("$.tasks[0].assignee.username").value("mario"));

            verify(taskService).getTasks(PROJECT_ID, new TaskCriteriaDTO());
        }

        @Test
        void getProjectTasks_shouldPassTheFiltersToTheService() throws Exception {
            TaskCriteriaDTO criteria = new TaskCriteriaDTO(List.of(STATE_ID, "other-state-id"),
                    List.of(TaskPriorityDTO.HIGH, TaskPriorityDTO.LOW), "login",
                    List.of(USER_ID, "other-user-id"), true);
            when(taskService.getTasks(PROJECT_ID, criteria)).thenReturn(new TaskListResponseDTO().total(12L).addTasksItem(task()));

            performWithPermissions(get(TASKS, PROJECT_ID)
                            .queryParam("state", STATE_ID, "other-state-id")
                            .queryParam("priority", "HIGH", "LOW")
                            .queryParam("text", "login")
                            .queryParam("assignee", USER_ID, "other-user-id")
                            .queryParam("unassigned", "true"),
                    TaskdulePermissions.PROJECT_READ)
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.tasks[0].id").value(TASK_ID));

            verify(taskService).getTasks(PROJECT_ID, criteria);
        }

        @Test
        void getProjectTasks_shouldReturnBadRequest_whenAPriorityIsUnknown() throws Exception {
            performWithPermissions(get(TASKS, PROJECT_ID).queryParam("priority", "URGENT"),
                    TaskdulePermissions.PROJECT_READ)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errorCode").value(CoreExceptionCodes.Validation.INVALID_REQUEST));

            verifyNoInteractions(taskService);
        }

        @Test
        void getProjectTasks_shouldReturnNotFound_whenTheProjectDoesNotExist() throws Exception {
            when(taskService.getTasks(PROJECT_ID, new TaskCriteriaDTO())).thenThrow(new ProjectNotFoundException(PROJECT_ID));

            performWithPermissions(get(TASKS, PROJECT_ID), TaskdulePermissions.PROJECT_READ)
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.errorCode").value(TaskduleExceptionCodes.Model.Project.NOT_FOUND));
        }
    }

    @Nested
    class CreateTask {

        @Test
        void createTask_shouldReturnCreatedWithTheTask_whenRequestIsValid() throws Exception {
            TaskCreateRequestDTO request = createRequest();
            when(taskService.createTask(PROJECT_ID, request)).thenReturn(task());

            performWithPermissions(json(post(TASKS, PROJECT_ID), request), TaskdulePermissions.PROJECT_READ)
                    .andExpect(status().isCreated())
                    .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                    .andExpect(jsonPath("$.id").value(TASK_ID))
                    .andExpect(jsonPath("$.key").value("ALPHA-1"));

            verify(taskService).createTask(PROJECT_ID, request);
        }

        @Test
        void createTask_shouldReturnBadRequestWithInvalidFields_whenNameIsBlank() throws Exception {
            performWithPermissions(json(post(TASKS, PROJECT_ID), createRequest().name(" ")))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errorCode").value(CoreExceptionCodes.Validation.INVALID_FIELDS))
                    .andExpect(jsonPath(FIELDS, containsInAnyOrder("name")));

            verifyNoInteractions(taskService);
        }

        @Test
        void createTask_shouldReturnBadRequestWithInvalidFields_whenNameAndDescriptionAreTooLong() throws Exception {
            performWithPermissions(json(post(TASKS, PROJECT_ID),
                            createRequest().name("N".repeat(256)).description("D".repeat(5001))))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath(FIELDS, containsInAnyOrder("name", "description")));

            verifyNoInteractions(taskService);
        }

        @Test
        void createTask_shouldReturnCreated_whenNameAndDescriptionHaveTheMaximumLength() throws Exception {
            TaskCreateRequestDTO request = createRequest().name("N".repeat(255)).description("D".repeat(5000));
            when(taskService.createTask(PROJECT_ID, request)).thenReturn(task());

            performWithPermissions(json(post(TASKS, PROJECT_ID), request), TaskdulePermissions.PROJECT_READ)
                    .andExpect(status().isCreated());
        }

        @Test
        void createTask_shouldReturnBadRequest_whenThePriorityIsUnknown() throws Exception {
            performWithPermissions(post(TASKS, PROJECT_ID)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"name": "Login page", "priority": "URGENT"}
                                    """))
                    .andExpect(status().isBadRequest());

            verifyNoInteractions(taskService);
        }

        @Test
        void createTask_shouldReturnNotFound_whenTheProjectDoesNotExist() throws Exception {
            TaskCreateRequestDTO request = createRequest();
            when(taskService.createTask(PROJECT_ID, request)).thenThrow(new ProjectNotFoundException(PROJECT_ID));

            performWithPermissions(json(post(TASKS, PROJECT_ID), request), TaskdulePermissions.PROJECT_READ)
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.errorCode").value(TaskduleExceptionCodes.Model.Project.NOT_FOUND));
        }
    }

    private MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, Object body) {
        return request.contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(body));
    }

    private static TaskResponseDTO task() {
        return new TaskResponseDTO().id(TASK_ID).key("ALPHA-1").name("Login page").priority(TaskPriorityDTO.MEDIUM)
                .state(new TaskStateResponseDTO().id(STATE_ID).name("To Do"))
                .assignee(new TaskAssigneeResponseDTO().userId(USER_ID).firstname("Mario").lastname("Rossi")
                        .username("mario"));
    }

    private static TaskCreateRequestDTO createRequest() {
        return new TaskCreateRequestDTO().name("Login page").description("Sign in form").priority(TaskPriorityDTO.HIGH)
                .assigneeId(USER_ID);
    }
}
