package com.marcoaga02.modularhub.modules.taskdule.api.controller;

import com.marcoaga02.modularhub.config.BaseControllerSecurityTest;
import com.marcoaga02.modularhub.modules.taskdule.domain.service.WorkflowService;
import com.marcoaga02.modularhub.modules.taskdule.security.WorkflowPermissions;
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

@WebMvcTest(WorkflowController.class)
@Import(WorkflowPermissions.class)
class WorkflowControllerSecurityTest extends BaseControllerSecurityTest {

    private static final String WORKFLOW_URL = "/taskdule/projects/project-uuid/workflow";
    private static final String STATE_URL = WORKFLOW_URL + "/states/state-uuid";

    private static final String STATE_BODY = """
            {
                "name": "Review",
                "initialState": false,
                "finalState": false
            }
            """;

    @MockitoBean
    private WorkflowService workflowService;

    @Nested
    class GetWorkflow {

        private MockHttpServletRequestBuilder request() {
            return get(WORKFLOW_URL);
        }

        @ParameterizedTest
        @ValueSource(strings = {
                TaskdulePermissions.PROJECT_READ,
                TaskdulePermissions.PROJECT_CREATE,
                TaskdulePermissions.PROJECT_UPDATE,
                TaskdulePermissions.PROJECT_DELETE,
                TaskdulePermissions.PROJECT_WORKFLOW_MANAGE,
                TaskdulePermissions.DEFAULT_WORKFLOW_MANAGE
        })
        void getWorkflow_shouldReturnOk_whenUserHasAnyTaskdulePermission(String permission) throws Exception {
            performWithPermissions(request(), permission).andExpect(status().isOk());
        }

        @Test
        void getWorkflow_shouldReturnForbidden_whenUserHasNoTaskdulePermission() throws Exception {
            assertForbidden(request(), OTHER_PERMISSION);

            verifyNoInteractions(workflowService);
        }

        @Test
        void getWorkflow_shouldReturnUnauthorized_whenNotAuthenticated() throws Exception {
            assertUnauthorized(request());

            verifyNoInteractions(workflowService);
        }
    }

    @Nested
    class CreateWorkflowState {

        private MockHttpServletRequestBuilder request() {
            return post(WORKFLOW_URL + "/states").contentType(MediaType.APPLICATION_JSON).content(STATE_BODY);
        }

        @Test
        void createWorkflowState_shouldReturnCreated_whenUserHasManagePermission() throws Exception {
            performWithPermissions(request(), TaskdulePermissions.PROJECT_WORKFLOW_MANAGE)
                    .andExpect(status().isCreated());
        }

        @Test
        void createWorkflowState_shouldReturnForbidden_whenUserHasOnlyProjectPermissions() throws Exception {
            assertForbiddenWithProjectPermissions(request());
        }

        @Test
        void createWorkflowState_shouldReturnUnauthorized_whenNotAuthenticated() throws Exception {
            assertUnauthorized(request());

            verifyNoInteractions(workflowService);
        }
    }

    @Nested
    class UpdateWorkflowState {

        private MockHttpServletRequestBuilder request() {
            return put(STATE_URL).contentType(MediaType.APPLICATION_JSON).content(STATE_BODY);
        }

        @Test
        void updateWorkflowState_shouldReturnOk_whenUserHasManagePermission() throws Exception {
            performWithPermissions(request(), TaskdulePermissions.PROJECT_WORKFLOW_MANAGE).andExpect(status().isOk());
        }

        @Test
        void updateWorkflowState_shouldReturnForbidden_whenUserHasOnlyProjectPermissions() throws Exception {
            assertForbiddenWithProjectPermissions(request());
        }

        @Test
        void updateWorkflowState_shouldReturnUnauthorized_whenNotAuthenticated() throws Exception {
            assertUnauthorized(request());

            verifyNoInteractions(workflowService);
        }
    }

    @Nested
    class DeleteWorkflowState {

        private MockHttpServletRequestBuilder request() {
            return delete(STATE_URL);
        }

        @Test
        void deleteWorkflowState_shouldReturnOk_whenUserHasManagePermission() throws Exception {
            performWithPermissions(request(), TaskdulePermissions.PROJECT_WORKFLOW_MANAGE)
                    .andExpect(status().isNoContent());
        }

        @Test
        void deleteWorkflowState_shouldReturnForbidden_whenUserHasOnlyProjectPermissions() throws Exception {
            assertForbiddenWithProjectPermissions(request());
        }

        @Test
        void deleteWorkflowState_shouldReturnUnauthorized_whenNotAuthenticated() throws Exception {
            assertUnauthorized(request());

            verifyNoInteractions(workflowService);
        }
    }

    @Nested
    class ReorderWorkflowStates {

        private MockHttpServletRequestBuilder request() {
            return put(WORKFLOW_URL + "/states/order")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""
                            {"stateIds": ["state-uuid"]}
                            """);
        }

        @Test
        void reorderWorkflowStates_shouldReturnOk_whenUserHasManagePermission() throws Exception {
            performWithPermissions(request(), TaskdulePermissions.PROJECT_WORKFLOW_MANAGE)
                    .andExpect(status().isNoContent());
        }

        @Test
        void reorderWorkflowStates_shouldReturnForbidden_whenUserHasOnlyProjectPermissions() throws Exception {
            assertForbiddenWithProjectPermissions(request());
        }

        @Test
        void reorderWorkflowStates_shouldReturnUnauthorized_whenNotAuthenticated() throws Exception {
            assertUnauthorized(request());

            verifyNoInteractions(workflowService);
        }
    }

    @Nested
    class UpdateWorkflowTransitions {

        private MockHttpServletRequestBuilder request() {
            return put(WORKFLOW_URL + "/transitions")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""
                            {"transitions": [{"from": "state-uuid", "to": "other-state-uuid"}]}
                            """);
        }

        @Test
        void updateWorkflowTransitions_shouldReturnOk_whenUserHasManagePermission() throws Exception {
            performWithPermissions(request(), TaskdulePermissions.PROJECT_WORKFLOW_MANAGE)
                    .andExpect(status().isNoContent());
        }

        @Test
        void updateWorkflowTransitions_shouldReturnForbidden_whenUserHasOnlyProjectPermissions() throws Exception {
            assertForbiddenWithProjectPermissions(request());
        }

        @Test
        void updateWorkflowTransitions_shouldReturnUnauthorized_whenNotAuthenticated() throws Exception {
            assertUnauthorized(request());

            verifyNoInteractions(workflowService);
        }
    }

    private void assertForbiddenWithProjectPermissions(MockHttpServletRequestBuilder request) throws Exception {
        assertForbidden(request,
                TaskdulePermissions.PROJECT_READ,
                TaskdulePermissions.PROJECT_CREATE,
                TaskdulePermissions.PROJECT_UPDATE,
                TaskdulePermissions.PROJECT_DELETE);

        verifyNoInteractions(workflowService);
    }
}
