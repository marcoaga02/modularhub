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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TaskController.class)
@Import(ProjectPermissions.class)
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
                TaskdulePermissions.PROJECT_MANAGE_ALL,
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
}
