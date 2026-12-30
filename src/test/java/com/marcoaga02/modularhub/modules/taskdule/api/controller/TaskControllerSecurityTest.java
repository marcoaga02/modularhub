package com.marcoaga02.modularhub.modules.taskdule.api.controller;

import com.marcoaga02.modularhub.config.BaseControllerSecurityTest;
import com.marcoaga02.modularhub.modules.taskdule.domain.service.TaskService;
import com.marcoaga02.modularhub.modules.taskdule.security.ProjectPermissions;
import com.marcoaga02.modularhub.modules.taskdule.util.constant.TaskdulePermissions;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TaskController.class)
@Import(ProjectPermissions.class)
class TaskControllerSecurityTest extends BaseControllerSecurityTest {

    private static final String TASKS_URL = "/taskdule/projects/project-uuid/tasks";
    private static final String TASK_URL = TASKS_URL + "/task-uuid";

    @MockitoBean
    private TaskService taskService;

    @Nested
    class GetProjectTasks {

        private MockHttpServletRequestBuilder request() {
            return get(TASKS_URL);
        }

        @ParameterizedTest
        @ValueSource(strings = {
                TaskdulePermissions.PROJECT_READ,
                TaskdulePermissions.PROJECT_CREATE,
                TaskdulePermissions.PROJECT_JOIN_ALL,
                TaskdulePermissions.PROJECT_ROLE_MANAGE,
                TaskdulePermissions.DEFAULT_WORKFLOW_MANAGE
        })
        void getProjectTasks_shouldReturnOk_whenUserHasAnyTaskdulePermission(String permission) throws Exception {
            performWithPermissions(request(), permission).andExpect(status().isOk());
        }

        @Test
        void getProjectTasks_shouldReturnForbidden_whenUserHasNoTaskdulePermission() throws Exception {
            assertForbidden(request(), OTHER_PERMISSION);

            verifyNoInteractions(taskService);
        }

        @Test
        void getProjectTasks_shouldReturnUnauthorized_whenNotAuthenticated() throws Exception {
            assertUnauthorized(request());

            verifyNoInteractions(taskService);
        }
    }

    @Nested
    class CreateTask {

        private MockHttpServletRequestBuilder request() {
            return post(TASKS_URL).contentType(MediaType.APPLICATION_JSON).content("""
                    {"name": "Login page"}
                    """);
        }

        @Test
        void createTask_shouldReturnCreated_whenUserCanAccessTaskdule() throws Exception {
            performWithPermissions(request(), TaskdulePermissions.PROJECT_READ).andExpect(status().isCreated());
        }

        @Test
        void createTask_shouldReturnForbidden_whenUserHasNoTaskdulePermission() throws Exception {
            assertForbidden(request(), OTHER_PERMISSION);

            verifyNoInteractions(taskService);
        }

        @Test
        void createTask_shouldReturnUnauthorized_whenNotAuthenticated() throws Exception {
            assertUnauthorized(request());

            verifyNoInteractions(taskService);
        }
    }

    @Nested
    class GetTask {

        private MockHttpServletRequestBuilder request() {
            return get(TASK_URL);
        }

        @Test
        void getTask_shouldReturnOk_whenUserCanAccessTaskdule() throws Exception {
            performWithPermissions(request(), TaskdulePermissions.PROJECT_READ).andExpect(status().isOk());
        }

        @Test
        void getTask_shouldReturnForbidden_whenUserHasNoTaskdulePermission() throws Exception {
            assertForbidden(request(), OTHER_PERMISSION);

            verifyNoInteractions(taskService);
        }

        @Test
        void getTask_shouldReturnUnauthorized_whenNotAuthenticated() throws Exception {
            assertUnauthorized(request());

            verifyNoInteractions(taskService);
        }
    }

    @Nested
    class UpdateTaskName {

        private MockHttpServletRequestBuilder request() {
            return putJson("/name", "{\"name\": \"Login\"}");
        }

        @Test
        void updateTaskName_shouldReturnOk_whenUserCanAccessTaskdule() throws Exception {
            performWithPermissions(request(), TaskdulePermissions.PROJECT_READ).andExpect(status().isOk());
        }

        @Test
        void updateTaskName_shouldReturnForbidden_whenUserHasNoTaskdulePermission() throws Exception {
            assertForbidden(request(), OTHER_PERMISSION);

            verifyNoInteractions(taskService);
        }

        @Test
        void updateTaskName_shouldReturnUnauthorized_whenNotAuthenticated() throws Exception {
            assertUnauthorized(request());

            verifyNoInteractions(taskService);
        }
    }

    @Nested
    class UpdateTaskDescription {

        private MockHttpServletRequestBuilder request() {
            return putJson("/description", "{}");
        }

        @Test
        void updateTaskDescription_shouldReturnOk_whenUserCanAccessTaskdule() throws Exception {
            performWithPermissions(request(), TaskdulePermissions.PROJECT_READ).andExpect(status().isOk());
        }

        @Test
        void updateTaskDescription_shouldReturnForbidden_whenUserHasNoTaskdulePermission() throws Exception {
            assertForbidden(request(), OTHER_PERMISSION);

            verifyNoInteractions(taskService);
        }

        @Test
        void updateTaskDescription_shouldReturnUnauthorized_whenNotAuthenticated() throws Exception {
            assertUnauthorized(request());

            verifyNoInteractions(taskService);
        }
    }

    @Nested
    class UpdateTaskPriority {

        private MockHttpServletRequestBuilder request() {
            return putJson("/priority", "{\"priority\": \"HIGH\"}");
        }

        @Test
        void updateTaskPriority_shouldReturnOk_whenUserCanAccessTaskdule() throws Exception {
            performWithPermissions(request(), TaskdulePermissions.PROJECT_READ).andExpect(status().isOk());
        }

        @Test
        void updateTaskPriority_shouldReturnForbidden_whenUserHasNoTaskdulePermission() throws Exception {
            assertForbidden(request(), OTHER_PERMISSION);

            verifyNoInteractions(taskService);
        }

        @Test
        void updateTaskPriority_shouldReturnUnauthorized_whenNotAuthenticated() throws Exception {
            assertUnauthorized(request());

            verifyNoInteractions(taskService);
        }
    }

    @Nested
    class UpdateTaskState {

        private MockHttpServletRequestBuilder request() {
            return putJson("/state", "{\"stateId\": \"state-uuid\"}");
        }

        @Test
        void updateTaskState_shouldReturnOk_whenUserCanAccessTaskdule() throws Exception {
            performWithPermissions(request(), TaskdulePermissions.PROJECT_READ).andExpect(status().isOk());
        }

        @Test
        void updateTaskState_shouldReturnForbidden_whenUserHasNoTaskdulePermission() throws Exception {
            assertForbidden(request(), OTHER_PERMISSION);

            verifyNoInteractions(taskService);
        }

        @Test
        void updateTaskState_shouldReturnUnauthorized_whenNotAuthenticated() throws Exception {
            assertUnauthorized(request());

            verifyNoInteractions(taskService);
        }
    }

    @Nested
    class UpdateTaskAssignee {

        private MockHttpServletRequestBuilder request() {
            return putJson("/assignee", "{}");
        }

        @Test
        void updateTaskAssignee_shouldReturnOk_whenUserCanAccessTaskdule() throws Exception {
            performWithPermissions(request(), TaskdulePermissions.PROJECT_READ).andExpect(status().isOk());
        }

        @Test
        void updateTaskAssignee_shouldReturnForbidden_whenUserHasNoTaskdulePermission() throws Exception {
            assertForbidden(request(), OTHER_PERMISSION);

            verifyNoInteractions(taskService);
        }

        @Test
        void updateTaskAssignee_shouldReturnUnauthorized_whenNotAuthenticated() throws Exception {
            assertUnauthorized(request());

            verifyNoInteractions(taskService);
        }
    }

    @Nested
    class UpdateTaskPosition {

        private MockHttpServletRequestBuilder request() {
            return putJson("/position", "{}");
        }

        @Test
        void updateTaskPosition_shouldReturnNoContent_whenUserCanAccessTaskdule() throws Exception {
            performWithPermissions(request(), TaskdulePermissions.PROJECT_READ).andExpect(status().isNoContent());
        }

        @Test
        void updateTaskPosition_shouldReturnForbidden_whenUserHasNoTaskdulePermission() throws Exception {
            assertForbidden(request(), OTHER_PERMISSION);

            verifyNoInteractions(taskService);
        }

        @Test
        void updateTaskPosition_shouldReturnUnauthorized_whenNotAuthenticated() throws Exception {
            assertUnauthorized(request());

            verifyNoInteractions(taskService);
        }
    }

    @Nested
    class DeleteTask {

        private MockHttpServletRequestBuilder request() {
            return delete(TASK_URL);
        }

        @Test
        void deleteTask_shouldReturnNoContent_whenUserCanAccessTaskdule() throws Exception {
            performWithPermissions(request(), TaskdulePermissions.PROJECT_READ).andExpect(status().isNoContent());
        }

        @Test
        void deleteTask_shouldReturnForbidden_whenUserHasNoTaskdulePermission() throws Exception {
            assertForbidden(request(), OTHER_PERMISSION);

            verifyNoInteractions(taskService);
        }

        @Test
        void deleteTask_shouldReturnUnauthorized_whenNotAuthenticated() throws Exception {
            assertUnauthorized(request());

            verifyNoInteractions(taskService);
        }
    }

    private static MockHttpServletRequestBuilder putJson(String path, String body) {
        return put(TASK_URL + path).contentType(MediaType.APPLICATION_JSON).content(body);
    }
}
