package com.marcoaga02.modularhub.modules.taskdule.api.controller;

import com.marcoaga02.modularhub.config.BaseControllerSecurityTest;
import com.marcoaga02.modularhub.modules.taskdule.domain.service.TaskService;
import com.marcoaga02.modularhub.modules.taskdule.security.TaskPermissions;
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

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TaskController.class)
@Import(TaskPermissions.class)
class TaskControllerSecurityTest extends BaseControllerSecurityTest {

    private static final String TASKS_URL = "/taskdule/projects/project-uuid/tasks";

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
                TaskdulePermissions.PROJECT_UPDATE,
                TaskdulePermissions.PROJECT_DELETE,
                TaskdulePermissions.PROJECT_WORKFLOW_MANAGE,
                TaskdulePermissions.DEFAULT_WORKFLOW_MANAGE,
                TaskdulePermissions.TASK_CREATE
        })
        void getProjectTasks_shouldReturnOk_whenUserHasAnyTaskdulePermission(String permission) throws Exception {
            when(taskService.getTasks(any())).thenReturn(List.of());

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
        void createTask_shouldReturnCreated_whenUserHasCreatePermission() throws Exception {
            performWithPermissions(request(), TaskdulePermissions.TASK_CREATE).andExpect(status().isCreated());
        }

        @Test
        void createTask_shouldReturnForbidden_whenUserHasOtherTaskdulePermissions() throws Exception {
            assertForbidden(request(),
                    TaskdulePermissions.PROJECT_READ,
                    TaskdulePermissions.PROJECT_CREATE,
                    TaskdulePermissions.PROJECT_UPDATE,
                    TaskdulePermissions.PROJECT_DELETE,
                    TaskdulePermissions.PROJECT_WORKFLOW_MANAGE,
                    TaskdulePermissions.DEFAULT_WORKFLOW_MANAGE);

            verifyNoInteractions(taskService);
        }

        @Test
        void createTask_shouldReturnUnauthorized_whenNotAuthenticated() throws Exception {
            assertUnauthorized(request());

            verifyNoInteractions(taskService);
        }
    }
}
