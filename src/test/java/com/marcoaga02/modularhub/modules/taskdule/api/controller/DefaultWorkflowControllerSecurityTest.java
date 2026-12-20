package com.marcoaga02.modularhub.modules.taskdule.api.controller;

import com.marcoaga02.modularhub.config.BaseControllerSecurityTest;
import com.marcoaga02.modularhub.modules.taskdule.domain.service.DefaultWorkflowService;
import com.marcoaga02.modularhub.modules.taskdule.security.DefaultWorkflowPermissions;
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

@WebMvcTest(DefaultWorkflowController.class)
@Import(DefaultWorkflowPermissions.class)
class DefaultWorkflowControllerSecurityTest extends BaseControllerSecurityTest {

    private static final String WORKFLOW_URL = "/taskdule/default-workflow";
    private static final String STATE_URL = WORKFLOW_URL + "/states/state-uuid";

    private static final String STATE_BODY = """
            {
                "translations": [{"language": "en", "name": "Review"}, {"language": "it", "name": "Revisione"}],
                "initialState": false,
                "finalState": false
            }
            """;

    @MockitoBean
    private DefaultWorkflowService defaultWorkflowService;

    @Nested
    class GetDefaultWorkflow {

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
        void getDefaultWorkflow_shouldReturnOk_whenUserHasAnyTaskdulePermission(String permission) throws Exception {
            performWithPermissions(request(), permission).andExpect(status().isOk());
        }

        @Test
        void getDefaultWorkflow_shouldReturnForbidden_whenUserHasNoTaskdulePermission() throws Exception {
            assertForbidden(request(), OTHER_PERMISSION);

            verifyNoInteractions(defaultWorkflowService);
        }

        @Test
        void getDefaultWorkflow_shouldReturnUnauthorized_whenNotAuthenticated() throws Exception {
            assertUnauthorized(request());

            verifyNoInteractions(defaultWorkflowService);
        }
    }

    @Nested
    class CreateDefaultWorkflowState {

        private MockHttpServletRequestBuilder request() {
            return post(WORKFLOW_URL + "/states").contentType(MediaType.APPLICATION_JSON).content(STATE_BODY);
        }

        @Test
        void createDefaultWorkflowState_shouldReturnCreated_whenUserHasManagePermission() throws Exception {
            performWithPermissions(request(), TaskdulePermissions.DEFAULT_WORKFLOW_MANAGE)
                    .andExpect(status().isCreated());
        }

        @Test
        void createDefaultWorkflowState_shouldReturnForbidden_whenUserLacksManagePermission() throws Exception {
            assertForbiddenWithOtherTaskdulePermissions(request());
        }

        @Test
        void createDefaultWorkflowState_shouldReturnUnauthorized_whenNotAuthenticated() throws Exception {
            assertUnauthorized(request());

            verifyNoInteractions(defaultWorkflowService);
        }
    }

    @Nested
    class UpdateDefaultWorkflowState {

        private MockHttpServletRequestBuilder request() {
            return put(STATE_URL).contentType(MediaType.APPLICATION_JSON).content(STATE_BODY);
        }

        @Test
        void updateDefaultWorkflowState_shouldReturnOk_whenUserHasManagePermission() throws Exception {
            performWithPermissions(request(), TaskdulePermissions.DEFAULT_WORKFLOW_MANAGE).andExpect(status().isOk());
        }

        @Test
        void updateDefaultWorkflowState_shouldReturnForbidden_whenUserLacksManagePermission() throws Exception {
            assertForbiddenWithOtherTaskdulePermissions(request());
        }

        @Test
        void updateDefaultWorkflowState_shouldReturnUnauthorized_whenNotAuthenticated() throws Exception {
            assertUnauthorized(request());

            verifyNoInteractions(defaultWorkflowService);
        }
    }

    @Nested
    class DeleteDefaultWorkflowState {

        private MockHttpServletRequestBuilder request() {
            return delete(STATE_URL);
        }

        @Test
        void deleteDefaultWorkflowState_shouldReturnOk_whenUserHasManagePermission() throws Exception {
            performWithPermissions(request(), TaskdulePermissions.DEFAULT_WORKFLOW_MANAGE)
                    .andExpect(status().isNoContent());
        }

        @Test
        void deleteDefaultWorkflowState_shouldReturnForbidden_whenUserLacksManagePermission() throws Exception {
            assertForbiddenWithOtherTaskdulePermissions(request());
        }

        @Test
        void deleteDefaultWorkflowState_shouldReturnUnauthorized_whenNotAuthenticated() throws Exception {
            assertUnauthorized(request());

            verifyNoInteractions(defaultWorkflowService);
        }
    }

    @Nested
    class ReorderDefaultWorkflowStates {

        private MockHttpServletRequestBuilder request() {
            return put(WORKFLOW_URL + "/states/order")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""
                            {"stateIds": ["state-uuid"]}
                            """);
        }

        @Test
        void reorderDefaultWorkflowStates_shouldReturnOk_whenUserHasManagePermission() throws Exception {
            performWithPermissions(request(), TaskdulePermissions.DEFAULT_WORKFLOW_MANAGE)
                    .andExpect(status().isNoContent());
        }

        @Test
        void reorderDefaultWorkflowStates_shouldReturnForbidden_whenUserLacksManagePermission() throws Exception {
            assertForbiddenWithOtherTaskdulePermissions(request());
        }

        @Test
        void reorderDefaultWorkflowStates_shouldReturnUnauthorized_whenNotAuthenticated() throws Exception {
            assertUnauthorized(request());

            verifyNoInteractions(defaultWorkflowService);
        }
    }

    @Nested
    class UpdateDefaultWorkflowTransitions {

        private MockHttpServletRequestBuilder request() {
            return put(WORKFLOW_URL + "/transitions")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""
                            {"transitions": [{"from": "state-uuid", "to": "other-state-uuid"}]}
                            """);
        }

        @Test
        void updateDefaultWorkflowTransitions_shouldReturnOk_whenUserHasManagePermission() throws Exception {
            performWithPermissions(request(), TaskdulePermissions.DEFAULT_WORKFLOW_MANAGE)
                    .andExpect(status().isNoContent());
        }

        @Test
        void updateDefaultWorkflowTransitions_shouldReturnForbidden_whenUserLacksManagePermission() throws Exception {
            assertForbiddenWithOtherTaskdulePermissions(request());
        }

        @Test
        void updateDefaultWorkflowTransitions_shouldReturnUnauthorized_whenNotAuthenticated() throws Exception {
            assertUnauthorized(request());

            verifyNoInteractions(defaultWorkflowService);
        }
    }

    private void assertForbiddenWithOtherTaskdulePermissions(MockHttpServletRequestBuilder request) throws Exception {
        assertForbidden(request,
                TaskdulePermissions.PROJECT_READ,
                TaskdulePermissions.PROJECT_CREATE,
                TaskdulePermissions.PROJECT_UPDATE,
                TaskdulePermissions.PROJECT_DELETE,
                TaskdulePermissions.PROJECT_WORKFLOW_MANAGE);

        verifyNoInteractions(defaultWorkflowService);
    }
}
