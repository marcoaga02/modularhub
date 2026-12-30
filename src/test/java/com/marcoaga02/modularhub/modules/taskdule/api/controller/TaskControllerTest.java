package com.marcoaga02.modularhub.modules.taskdule.api.controller;

import com.marcoaga02.modularhub.config.BaseControllerTest;
import com.marcoaga02.modularhub.core.api.exception.CoreExceptionCodes;
import com.marcoaga02.modularhub.core.api.exception.GlobalExceptionHandler;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskAssigneeUpdateRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskCreateRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskCriteriaDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskDescriptionUpdateRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskDetailResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskListResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskNameUpdateRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskPositionUpdateRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskPriorityDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskPriorityUpdateRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskStateResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskStateUpdateRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskUserResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.TaskduleExceptionCodes;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.project.ProjectNotFoundException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.project.ProjectPermissionRequiredException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.task.TaskNotFoundException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.task.TaskTransitionNotAllowedException;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.ProjectPermission;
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

import java.time.OffsetDateTime;
import java.util.List;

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

@WebMvcTest(TaskController.class)
@Import(ProjectPermissions.class)
class TaskControllerTest extends BaseControllerTest {

    private static final String PROJECT_ID = "project-id";
    private static final String TASK_ID = "task-id";
    private static final String STATE_ID = "state-id";
    private static final String USER_ID = "user-id";
    private static final String TASKS = "/taskdule/projects/{projectUuid}/tasks";
    private static final String TASK = TASKS + "/{taskUuid}";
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

    @Nested
    class GetTask {

        @Test
        void getTask_shouldReturnTheTaskWithItsAuthorAndLastChange() throws Exception {
            when(taskService.getTask(PROJECT_ID, TASK_ID)).thenReturn(detail());

            performWithPermissions(get(TASK, PROJECT_ID, TASK_ID), TaskdulePermissions.PROJECT_READ)
                    .andExpect(status().isOk())
                    .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                    .andExpect(jsonPath("$.id").value(TASK_ID))
                    .andExpect(jsonPath("$.key").value("ALPHA-1"))
                    .andExpect(jsonPath("$.createdOn").value("2026-12-01T10:00:00Z"))
                    .andExpect(jsonPath("$.createdBy.userId").value(USER_ID))
                    .andExpect(jsonPath("$.updatedOn").value("2026-12-02T11:00:00Z"))
                    .andExpect(jsonPath("$.updatedBy.userId").value("editor-id"));

            verify(taskService).getTask(PROJECT_ID, TASK_ID);
        }

        @Test
        void getTask_shouldReturnNotFound_whenTheTaskDoesNotExist() throws Exception {
            when(taskService.getTask(PROJECT_ID, TASK_ID)).thenThrow(new TaskNotFoundException(TASK_ID));

            performWithPermissions(get(TASK, PROJECT_ID, TASK_ID), TaskdulePermissions.PROJECT_READ)
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.errorCode").value(TaskduleExceptionCodes.Model.Task.NOT_FOUND));
        }
    }

    @Nested
    class UpdateTaskName {

        @Test
        void updateTaskName_shouldReturnTheUpdatedTask() throws Exception {
            TaskNameUpdateRequestDTO request = new TaskNameUpdateRequestDTO().name("Login");
            when(taskService.updateName(PROJECT_ID, TASK_ID, request)).thenReturn(detail());

            performWithPermissions(json(put(TASK + "/name", PROJECT_ID, TASK_ID), request),
                    TaskdulePermissions.PROJECT_READ)
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(TASK_ID));

            verify(taskService).updateName(PROJECT_ID, TASK_ID, request);
        }

        @Test
        void updateTaskName_shouldReturnBadRequestWithInvalidFields_whenNameIsBlank() throws Exception {
            performWithPermissions(json(put(TASK + "/name", PROJECT_ID, TASK_ID),
                    new TaskNameUpdateRequestDTO().name(" ")))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errorCode").value(CoreExceptionCodes.Validation.INVALID_FIELDS))
                    .andExpect(jsonPath(FIELDS, containsInAnyOrder("name")));

            verifyNoInteractions(taskService);
        }

        @Test
        void updateTaskName_shouldReturnBadRequestWithInvalidFields_whenNameIsTooLong() throws Exception {
            performWithPermissions(json(put(TASK + "/name", PROJECT_ID, TASK_ID),
                    new TaskNameUpdateRequestDTO().name("N".repeat(256))))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errorCode").value(CoreExceptionCodes.Validation.INVALID_FIELDS))
                    .andExpect(jsonPath(FIELDS, containsInAnyOrder("name")));

            verifyNoInteractions(taskService);
        }
    }

    @Nested
    class UpdateTaskDescription {

        @Test
        void updateTaskDescription_shouldReturnTheUpdatedTask() throws Exception {
            TaskDescriptionUpdateRequestDTO request = new TaskDescriptionUpdateRequestDTO().description("Details");
            when(taskService.updateDescription(PROJECT_ID, TASK_ID, request)).thenReturn(detail());

            performWithPermissions(json(put(TASK + "/description", PROJECT_ID, TASK_ID), request),
                    TaskdulePermissions.PROJECT_READ)
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(TASK_ID));

            verify(taskService).updateDescription(PROJECT_ID, TASK_ID, request);
        }

        @Test
        void updateTaskDescription_shouldReturnBadRequestWithInvalidFields_whenDescriptionIsTooLong() throws Exception {
            performWithPermissions(json(put(TASK + "/description", PROJECT_ID, TASK_ID),
                    new TaskDescriptionUpdateRequestDTO().description("D".repeat(5001))))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errorCode").value(CoreExceptionCodes.Validation.INVALID_FIELDS))
                    .andExpect(jsonPath(FIELDS, containsInAnyOrder("description")));

            verifyNoInteractions(taskService);
        }
    }

    @Nested
    class UpdateTaskPriority {

        @Test
        void updateTaskPriority_shouldReturnTheUpdatedTask() throws Exception {
            TaskPriorityUpdateRequestDTO request = new TaskPriorityUpdateRequestDTO().priority(TaskPriorityDTO.HIGH);
            when(taskService.updatePriority(PROJECT_ID, TASK_ID, request)).thenReturn(detail());

            performWithPermissions(json(put(TASK + "/priority", PROJECT_ID, TASK_ID), request),
                    TaskdulePermissions.PROJECT_READ)
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(TASK_ID));

            verify(taskService).updatePriority(PROJECT_ID, TASK_ID, request);
        }

        @Test
        void updateTaskPriority_shouldReturnBadRequestWithInvalidFields_whenPriorityIsMissing() throws Exception {
            performWithPermissions(json(put(TASK + "/priority", PROJECT_ID, TASK_ID),
                    new TaskPriorityUpdateRequestDTO()))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errorCode").value(CoreExceptionCodes.Validation.INVALID_FIELDS))
                    .andExpect(jsonPath(FIELDS, containsInAnyOrder("priority")));

            verifyNoInteractions(taskService);
        }
    }

    @Nested
    class UpdateTaskState {

        @Test
        void updateTaskState_shouldReturnTheUpdatedTask() throws Exception {
            TaskStateUpdateRequestDTO request = new TaskStateUpdateRequestDTO().stateId(STATE_ID);
            when(taskService.updateState(PROJECT_ID, TASK_ID, request)).thenReturn(detail());

            performWithPermissions(json(put(TASK + "/state", PROJECT_ID, TASK_ID), request),
                    TaskdulePermissions.PROJECT_READ)
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(TASK_ID));

            verify(taskService).updateState(PROJECT_ID, TASK_ID, request);
        }

        @Test
        void updateTaskState_shouldReturnBadRequestWithInvalidFields_whenStateIsMissing() throws Exception {
            performWithPermissions(json(put(TASK + "/state", PROJECT_ID, TASK_ID),
                    new TaskStateUpdateRequestDTO()))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errorCode").value(CoreExceptionCodes.Validation.INVALID_FIELDS))
                    .andExpect(jsonPath(FIELDS, containsInAnyOrder("stateId")));

            verifyNoInteractions(taskService);
        }

        @Test
        void updateTaskState_shouldReturnConflict_whenTheTransitionIsNotAllowed() throws Exception {
            TaskStateUpdateRequestDTO request = new TaskStateUpdateRequestDTO().stateId(STATE_ID);
            when(taskService.updateState(PROJECT_ID, TASK_ID, request))
                    .thenThrow(new TaskTransitionNotAllowedException("current-state-id", STATE_ID));

            performWithPermissions(json(put(TASK + "/state", PROJECT_ID, TASK_ID), request),
                    TaskdulePermissions.PROJECT_READ)
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.errorCode")
                            .value(TaskduleExceptionCodes.Model.Task.TRANSITION_NOT_ALLOWED));
        }
    }

    @Nested
    class UpdateTaskAssignee {

        @Test
        void updateTaskAssignee_shouldReturnTheUpdatedTask() throws Exception {
            TaskAssigneeUpdateRequestDTO request = new TaskAssigneeUpdateRequestDTO().assigneeId(USER_ID);
            when(taskService.updateAssignee(PROJECT_ID, TASK_ID, request)).thenReturn(detail());

            performWithPermissions(json(put(TASK + "/assignee", PROJECT_ID, TASK_ID), request),
                    TaskdulePermissions.PROJECT_READ)
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(TASK_ID));

            verify(taskService).updateAssignee(PROJECT_ID, TASK_ID, request);
        }
    }

    @Nested
    class UpdateTaskPosition {

        @Test
        void updateTaskPosition_shouldReturnNoContent() throws Exception {
            TaskPositionUpdateRequestDTO request = new TaskPositionUpdateRequestDTO().afterTaskId("previous-id");

            performWithPermissions(json(put(TASK + "/position", PROJECT_ID, TASK_ID), request),
                    TaskdulePermissions.PROJECT_READ)
                    .andExpect(status().isNoContent());

            verify(taskService).updatePosition(PROJECT_ID, TASK_ID, request);
        }
    }

    @Nested
    class DeleteTask {

        @Test
        void deleteTask_shouldReturnNoContent() throws Exception {
            performWithPermissions(delete(TASK, PROJECT_ID, TASK_ID), TaskdulePermissions.PROJECT_READ)
                    .andExpect(status().isNoContent());

            verify(taskService).deleteTask(PROJECT_ID, TASK_ID);
        }

        @Test
        void deleteTask_shouldReturnForbidden_whenTheUserCannotDeleteTheTask() throws Exception {
            doThrow(new ProjectPermissionRequiredException(PROJECT_ID, ProjectPermission.TASK_DELETE))
                    .when(taskService).deleteTask(PROJECT_ID, TASK_ID);

            performWithPermissions(delete(TASK, PROJECT_ID, TASK_ID), TaskdulePermissions.PROJECT_READ)
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.errorCode").value(TaskduleExceptionCodes.Model.Project.PERMISSION_REQUIRED));
        }
    }

    private MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, Object body) {
        return request.contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(body));
    }

    private static TaskResponseDTO task() {
        return new TaskResponseDTO().id(TASK_ID).key("ALPHA-1").name("Login page").priority(TaskPriorityDTO.MEDIUM)
                .state(new TaskStateResponseDTO().id(STATE_ID).name("To Do"))
                .assignee(new TaskUserResponseDTO().userId(USER_ID).firstname("Mario").lastname("Rossi")
                        .username("mario"));
    }

    private static TaskDetailResponseDTO detail() {
        return new TaskDetailResponseDTO().id(TASK_ID).key("ALPHA-1").name("Login page")
                .priority(TaskPriorityDTO.MEDIUM)
                .state(new TaskStateResponseDTO().id(STATE_ID).name("To Do"))
                .createdOn(OffsetDateTime.parse("2026-12-01T10:00:00Z"))
                .createdBy(new TaskUserResponseDTO().userId(USER_ID))
                .updatedOn(OffsetDateTime.parse("2026-12-02T11:00:00Z"))
                .updatedBy(new TaskUserResponseDTO().userId("editor-id"));
    }

    private static TaskCreateRequestDTO createRequest() {
        return new TaskCreateRequestDTO().name("Login page").description("Sign in form").priority(TaskPriorityDTO.HIGH)
                .assigneeId(USER_ID);
    }
}
