package com.marcoaga02.modularhub.modules.taskdule.api.controller;

import com.marcoaga02.modularhub.config.BaseControllerTest;
import com.marcoaga02.modularhub.core.api.exception.CoreExceptionCodes;
import com.marcoaga02.modularhub.core.api.exception.GlobalExceptionHandler;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.WorkflowResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.WorkflowStateOrderRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.WorkflowStateRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.WorkflowStateResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.WorkflowTransitionDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.WorkflowTransitionsRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.TaskduleExceptionCodes;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.project.ProjectNotFoundException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.workflow.FinalStateException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.workflow.InitialFinalStateException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.workflow.InitialStateException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.workflow.InvalidStateOrderException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.workflow.InvalidTransitionException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.workflow.TargetStateException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.workflow.WorkflowStateAlreadyExistsException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.workflow.WorkflowStateNotFoundException;
import com.marcoaga02.modularhub.modules.taskdule.domain.service.WorkflowService;
import com.marcoaga02.modularhub.modules.taskdule.security.WorkflowPermissions;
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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(WorkflowController.class)
@Import(WorkflowPermissions.class)
class WorkflowControllerTest extends BaseControllerTest {

    private static final String PROJECT_ID = "project-id";
    private static final String STATE_ID = "state-id";
    private static final String OTHER_STATE_ID = "other-state-id";
    private static final String WORKFLOW = "/taskdule/projects/{uuid}/workflow";
    private static final String STATES = WORKFLOW + "/states";
    private static final String STATE = STATES + "/{stateUuid}";
    private static final String ORDER = STATES + "/order";
    private static final String TRANSITIONS = WORKFLOW + "/transitions";
    private static final String FIELDS = "$.params." + GlobalExceptionHandler.FIELDS_PARAM;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private WorkflowService workflowService;

    @Nested
    class GetWorkflow {

        @Test
        void getWorkflow_shouldReturnOkWithStatesAndTransitions() throws Exception {
            when(workflowService.getWorkflow(PROJECT_ID)).thenReturn(workflow());

            performWithPermissions(get(WORKFLOW, PROJECT_ID), TaskdulePermissions.PROJECT_READ)
                    .andExpect(status().isOk())
                    .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                    .andExpect(jsonPath("$.states[0].id").value(STATE_ID))
                    .andExpect(jsonPath("$.states[0].name").value("To Do"))
                    .andExpect(jsonPath("$.states[0].initialState").value(true))
                    .andExpect(jsonPath("$.states[0].finalState").value(false))
                    .andExpect(jsonPath("$.states[0].taskCount").value(2))
                    .andExpect(jsonPath("$.transitions[0].from").value(STATE_ID))
                    .andExpect(jsonPath("$.transitions[0].to").value(OTHER_STATE_ID));

            verify(workflowService).getWorkflow(PROJECT_ID);
        }

        @Test
        void getWorkflow_shouldReturnNotFound_whenProjectDoesNotExist() throws Exception {
            when(workflowService.getWorkflow(PROJECT_ID)).thenThrow(new ProjectNotFoundException(PROJECT_ID));

            performWithPermissions(get(WORKFLOW, PROJECT_ID), TaskdulePermissions.PROJECT_READ)
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.errorCode").value(TaskduleExceptionCodes.Model.Project.NOT_FOUND));
        }
    }

    @Nested
    class CreateWorkflowState {

        @Test
        void createWorkflowState_shouldReturnCreatedWithTheState_whenRequestIsValid() throws Exception {
            WorkflowStateRequestDTO request = stateRequest();
            when(workflowService.createState(PROJECT_ID, request)).thenReturn(state());

            performWithPermissions(json(post(STATES, PROJECT_ID), request), TaskdulePermissions.PROJECT_WORKFLOW_MANAGE)
                    .andExpect(status().isCreated())
                    .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                    .andExpect(jsonPath("$.id").value(STATE_ID))
                    .andExpect(jsonPath("$.name").value("To Do"))
                    .andExpect(jsonPath("$.initialState").value(true))
                    .andExpect(jsonPath("$.finalState").value(false))
                    .andExpect(jsonPath("$.taskCount").value(2));

            verify(workflowService).createState(PROJECT_ID, request);
        }

        @Test
        void createWorkflowState_shouldReturnBadRequestWithInvalidFields_whenNameIsBlankAndFlagsAreMissing()
                throws Exception {
            performWithPermissions(json(post(STATES, PROJECT_ID), new WorkflowStateRequestDTO().name(" ")),
                    TaskdulePermissions.PROJECT_WORKFLOW_MANAGE)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errorCode").value(CoreExceptionCodes.Validation.INVALID_FIELDS))
                    .andExpect(jsonPath(FIELDS, containsInAnyOrder("name", "initialState", "finalState")));

            verifyNoInteractions(workflowService);
        }

        @Test
        void createWorkflowState_shouldReturnBadRequestWithInvalidFields_whenNameIsTooLong() throws Exception {
            performWithPermissions(json(post(STATES, PROJECT_ID), stateRequest().name("N".repeat(51))),
                    TaskdulePermissions.PROJECT_WORKFLOW_MANAGE)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath(FIELDS).value("name"));

            verifyNoInteractions(workflowService);
        }

        @Test
        void createWorkflowState_shouldAcceptANameAtTheMaximumLength() throws Exception {
            WorkflowStateRequestDTO request = stateRequest().name("N".repeat(50));
            when(workflowService.createState(PROJECT_ID, request)).thenReturn(state());

            performWithPermissions(json(post(STATES, PROJECT_ID), request), TaskdulePermissions.PROJECT_WORKFLOW_MANAGE)
                    .andExpect(status().isCreated());

            verify(workflowService).createState(PROJECT_ID, request);
        }

        @Test
        void createWorkflowState_shouldReturnConflictWithValue_whenNameIsTaken() throws Exception {
            when(workflowService.createState(eq(PROJECT_ID), any()))
                    .thenThrow(new WorkflowStateAlreadyExistsException("Review"));

            performWithPermissions(json(post(STATES, PROJECT_ID), stateRequest()),
                    TaskdulePermissions.PROJECT_WORKFLOW_MANAGE)
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.errorCode").value(TaskduleExceptionCodes.Model.WorkflowState.ALREADY_EXISTS))
                    .andExpect(jsonPath("$.params.value").value("Review"));
        }

        @Test
        void createWorkflowState_shouldReturnBadRequest_whenTheStateIsBothInitialAndFinal() throws Exception {
            when(workflowService.createState(eq(PROJECT_ID), any())).thenThrow(new InitialFinalStateException());

            performWithPermissions(json(post(STATES, PROJECT_ID), stateRequest()),
                    TaskdulePermissions.PROJECT_WORKFLOW_MANAGE)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errorCode")
                            .value(TaskduleExceptionCodes.Model.WorkflowState.INITIAL_AND_FINAL));
        }
    }

    @Nested
    class UpdateWorkflowState {

        @Test
        void updateWorkflowState_shouldReturnOkWithTheState_whenRequestIsValid() throws Exception {
            WorkflowStateRequestDTO request = stateRequest();
            when(workflowService.updateState(PROJECT_ID, STATE_ID, request)).thenReturn(state());

            performWithPermissions(json(put(STATE, PROJECT_ID, STATE_ID), request),
                    TaskdulePermissions.PROJECT_WORKFLOW_MANAGE)
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(STATE_ID));

            verify(workflowService).updateState(PROJECT_ID, STATE_ID, request);
        }

        @Test
        void updateWorkflowState_shouldReturnBadRequestWithInvalidFields_whenNameIsBlank() throws Exception {
            performWithPermissions(json(put(STATE, PROJECT_ID, STATE_ID), stateRequest().name(" ")),
                    TaskdulePermissions.PROJECT_WORKFLOW_MANAGE)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath(FIELDS).value("name"));

            verifyNoInteractions(workflowService);
        }

        @Test
        void updateWorkflowState_shouldReturnNotFound_whenStateDoesNotExist() throws Exception {
            when(workflowService.updateState(eq(PROJECT_ID), eq(STATE_ID), any()))
                    .thenThrow(new WorkflowStateNotFoundException(STATE_ID));

            performWithPermissions(json(put(STATE, PROJECT_ID, STATE_ID), stateRequest()),
                    TaskdulePermissions.PROJECT_WORKFLOW_MANAGE)
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.errorCode").value(TaskduleExceptionCodes.Model.WorkflowState.NOT_FOUND));
        }

        @Test
        void updateWorkflowState_shouldReturnConflict_whenTheInitialFlagIsRemovedFromTheInitialState() throws Exception {
            when(workflowService.updateState(eq(PROJECT_ID), eq(STATE_ID), any()))
                    .thenThrow(InitialStateException.required());

            performWithPermissions(json(put(STATE, PROJECT_ID, STATE_ID), stateRequest()),
                    TaskdulePermissions.PROJECT_WORKFLOW_MANAGE)
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.errorCode")
                            .value(TaskduleExceptionCodes.Model.WorkflowState.INITIAL_REQUIRED));
        }

        @Test
        void updateWorkflowState_shouldReturnConflict_whenTheLastFinalStateLosesItsFlag() throws Exception {
            when(workflowService.updateState(eq(PROJECT_ID), eq(STATE_ID), any())).thenThrow(new FinalStateException());

            performWithPermissions(json(put(STATE, PROJECT_ID, STATE_ID), stateRequest()),
                    TaskdulePermissions.PROJECT_WORKFLOW_MANAGE)
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.errorCode").value(TaskduleExceptionCodes.Model.WorkflowState.LAST_FINAL));
        }
    }

    @Nested
    class DeleteWorkflowState {

        @Test
        void deleteWorkflowState_shouldReturnNoContent() throws Exception {
            performWithPermissions(delete(STATE, PROJECT_ID, STATE_ID), TaskdulePermissions.PROJECT_WORKFLOW_MANAGE)
                    .andExpect(status().isNoContent())
                    .andExpect(content().string(""));

            verify(workflowService).deleteState(PROJECT_ID, STATE_ID, null);
        }

        @Test
        void deleteWorkflowState_shouldPassTheTargetStateToTheService() throws Exception {
            performWithPermissions(delete(STATE, PROJECT_ID, STATE_ID).param("targetStateUuid", OTHER_STATE_ID),
                    TaskdulePermissions.PROJECT_WORKFLOW_MANAGE)
                    .andExpect(status().isNoContent());

            verify(workflowService).deleteState(PROJECT_ID, STATE_ID, OTHER_STATE_ID);
        }

        @Test
        void deleteWorkflowState_shouldReturnBadRequest_whenTheStateHasTasksAndNoTargetIsGiven() throws Exception {
            doThrow(TargetStateException.required()).when(workflowService).deleteState(PROJECT_ID, STATE_ID, null);

            performWithPermissions(delete(STATE, PROJECT_ID, STATE_ID), TaskdulePermissions.PROJECT_WORKFLOW_MANAGE)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errorCode")
                            .value(TaskduleExceptionCodes.Model.WorkflowState.TARGET_REQUIRED));
        }

        @Test
        void deleteWorkflowState_shouldReturnConflict_whenTheStateIsInitial() throws Exception {
            doThrow(InitialStateException.notDeletable()).when(workflowService).deleteState(PROJECT_ID, STATE_ID, null);

            performWithPermissions(delete(STATE, PROJECT_ID, STATE_ID), TaskdulePermissions.PROJECT_WORKFLOW_MANAGE)
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.errorCode")
                            .value(TaskduleExceptionCodes.Model.WorkflowState.INITIAL_NOT_DELETABLE));
        }
    }

    @Nested
    class ReorderWorkflowStates {

        @Test
        void reorderWorkflowStates_shouldReturnNoContent() throws Exception {
            WorkflowStateOrderRequestDTO request = new WorkflowStateOrderRequestDTO()
                    .stateIds(List.of(OTHER_STATE_ID, STATE_ID));

            performWithPermissions(json(put(ORDER, PROJECT_ID), request), TaskdulePermissions.PROJECT_WORKFLOW_MANAGE)
                    .andExpect(status().isNoContent())
                    .andExpect(content().string(""));

            verify(workflowService).reorderStates(PROJECT_ID, request);
        }

        @Test
        void reorderWorkflowStates_shouldReturnBadRequestWithInvalidFields_whenStateIdsAreMissing() throws Exception {
            performWithPermissions(json(put(ORDER, PROJECT_ID), new WorkflowStateOrderRequestDTO().stateIds(null)),
                    TaskdulePermissions.PROJECT_WORKFLOW_MANAGE)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath(FIELDS).value("stateIds"));

            verifyNoInteractions(workflowService);
        }

        @Test
        void reorderWorkflowStates_shouldReturnBadRequest_whenTheOrderDoesNotMatchTheStates() throws Exception {
            doThrow(new InvalidStateOrderException()).when(workflowService).reorderStates(eq(PROJECT_ID), any());

            performWithPermissions(json(put(ORDER, PROJECT_ID), new WorkflowStateOrderRequestDTO().stateIds(List.of())),
                    TaskdulePermissions.PROJECT_WORKFLOW_MANAGE)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errorCode").value(TaskduleExceptionCodes.Model.WorkflowState.INVALID_ORDER));
        }
    }

    @Nested
    class UpdateWorkflowTransitions {

        @Test
        void updateWorkflowTransitions_shouldReturnNoContent() throws Exception {
            WorkflowTransitionsRequestDTO request = new WorkflowTransitionsRequestDTO().transitions(Set.of(transition()));

            performWithPermissions(json(put(TRANSITIONS, PROJECT_ID), request),
                    TaskdulePermissions.PROJECT_WORKFLOW_MANAGE)
                    .andExpect(status().isNoContent())
                    .andExpect(content().string(""));

            verify(workflowService).updateTransitions(PROJECT_ID, request);
        }

        @Test
        void updateWorkflowTransitions_shouldReturnBadRequestWithInvalidFields_whenATransitionHasNoTarget()
                throws Exception {
            WorkflowTransitionsRequestDTO request = new WorkflowTransitionsRequestDTO()
                    .transitions(Set.of(new WorkflowTransitionDTO().from(STATE_ID)));

            performWithPermissions(json(put(TRANSITIONS, PROJECT_ID), request),
                    TaskdulePermissions.PROJECT_WORKFLOW_MANAGE)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath(FIELDS).value("transitions[].to"));

            verifyNoInteractions(workflowService);
        }

        @Test
        void updateWorkflowTransitions_shouldReturnBadRequest_whenATransitionIsInvalid() throws Exception {
            doThrow(InvalidTransitionException.selfLoop()).when(workflowService).updateTransitions(eq(PROJECT_ID), any());

            performWithPermissions(json(put(TRANSITIONS, PROJECT_ID),
                            new WorkflowTransitionsRequestDTO().transitions(Set.of(transition()))),
                    TaskdulePermissions.PROJECT_WORKFLOW_MANAGE)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errorCode").value(TaskduleExceptionCodes.Model.WorkflowTransition.SELF_LOOP));
        }
    }

    private MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, Object body) {
        return request.contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(body));
    }

    private static WorkflowResponseDTO workflow() {
        return new WorkflowResponseDTO().states(List.of(state())).transitions(List.of(transition()));
    }

    private static WorkflowStateResponseDTO state() {
        return new WorkflowStateResponseDTO().id(STATE_ID).name("To Do").initialState(true).finalState(false).taskCount(2L);
    }

    private static WorkflowTransitionDTO transition() {
        return new WorkflowTransitionDTO().from(STATE_ID).to(OTHER_STATE_ID);
    }

    private static WorkflowStateRequestDTO stateRequest() {
        return new WorkflowStateRequestDTO().name("Review").initialState(false).finalState(false);
    }
}
