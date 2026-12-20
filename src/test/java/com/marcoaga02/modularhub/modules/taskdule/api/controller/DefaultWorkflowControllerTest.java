package com.marcoaga02.modularhub.modules.taskdule.api.controller;

import com.marcoaga02.modularhub.config.BaseControllerTest;
import com.marcoaga02.modularhub.core.api.dto.LanguageDTO;
import com.marcoaga02.modularhub.core.api.exception.CoreExceptionCodes;
import com.marcoaga02.modularhub.core.api.exception.GlobalExceptionHandler;
import com.marcoaga02.modularhub.core.domain.model.Language;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.DefaultWorkflowResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.DefaultWorkflowStateRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.DefaultWorkflowStateResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.DefaultWorkflowStateTranslationDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.WorkflowStateOrderRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.WorkflowTransitionDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.WorkflowTransitionsRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.TaskduleExceptionCodes;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.workflow.InitialStateException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.workflow.InvalidStateOrderException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.workflow.InvalidTransitionException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.workflow.InvalidWorkflowStateTranslationsException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.workflow.WorkflowStateAlreadyExistsException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.workflow.WorkflowStateNotFoundException;
import com.marcoaga02.modularhub.modules.taskdule.domain.service.DefaultWorkflowService;
import com.marcoaga02.modularhub.modules.taskdule.security.DefaultWorkflowPermissions;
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

@WebMvcTest(DefaultWorkflowController.class)
@Import(DefaultWorkflowPermissions.class)
class DefaultWorkflowControllerTest extends BaseControllerTest {

    private static final String STATE_ID = "state-id";
    private static final String OTHER_STATE_ID = "other-state-id";
    private static final String WORKFLOW = "/taskdule/default-workflow";
    private static final String STATES = WORKFLOW + "/states";
    private static final String STATE = STATES + "/{stateUuid}";
    private static final String ORDER = STATES + "/order";
    private static final String TRANSITIONS = WORKFLOW + "/transitions";
    private static final String FIELDS = "$.params." + GlobalExceptionHandler.FIELDS_PARAM;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private DefaultWorkflowService defaultWorkflowService;

    @Nested
    class GetDefaultWorkflow {

        @Test
        void getDefaultWorkflow_shouldReturnOkWithStatesAndTransitions() throws Exception {
            when(defaultWorkflowService.getDefaultWorkflow()).thenReturn(workflow());

            performWithPermissions(get(WORKFLOW), TaskdulePermissions.PROJECT_READ)
                    .andExpect(status().isOk())
                    .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                    .andExpect(jsonPath("$.states[0].id").value(STATE_ID))
                    .andExpect(jsonPath("$.states[0].translations[0].language").value("en"))
                    .andExpect(jsonPath("$.states[0].translations[0].name").value("To Do"))
                    .andExpect(jsonPath("$.states[0].initialState").value(true))
                    .andExpect(jsonPath("$.states[0].finalState").value(false))
                    .andExpect(jsonPath("$.transitions[0].from").value(STATE_ID))
                    .andExpect(jsonPath("$.transitions[0].to").value(OTHER_STATE_ID));
        }
    }

    @Nested
    class CreateDefaultWorkflowState {

        @Test
        void createDefaultWorkflowState_shouldReturnCreatedWithTheState_whenRequestIsValid() throws Exception {
            DefaultWorkflowStateRequestDTO request = stateRequest();
            when(defaultWorkflowService.createState(request)).thenReturn(state());

            performWithPermissions(json(post(STATES), request), TaskdulePermissions.DEFAULT_WORKFLOW_MANAGE)
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.id").value(STATE_ID))
                    .andExpect(jsonPath("$.translations[0].name").value("To Do"));

            verify(defaultWorkflowService).createState(request);
        }

        @Test
        void createDefaultWorkflowState_shouldReturnBadRequestWithInvalidFields_whenFieldsAreMissing()
                throws Exception {
            performWithPermissions(json(post(STATES), new DefaultWorkflowStateRequestDTO().translations(null)),
                    TaskdulePermissions.DEFAULT_WORKFLOW_MANAGE)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errorCode").value(CoreExceptionCodes.Validation.INVALID_FIELDS))
                    .andExpect(jsonPath(FIELDS, containsInAnyOrder("translations", "initialState", "finalState")));

            verifyNoInteractions(defaultWorkflowService);
        }

        @Test
        void createDefaultWorkflowState_shouldReturnBadRequestWithInvalidFields_whenANameIsBlankOrTooLong()
                throws Exception {
            DefaultWorkflowStateRequestDTO request = stateRequest().translations(List.of(
                    translation(LanguageDTO.EN, " "), translation(LanguageDTO.IT, "N".repeat(51))));

            performWithPermissions(json(post(STATES), request), TaskdulePermissions.DEFAULT_WORKFLOW_MANAGE)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath(FIELDS, containsInAnyOrder("translations[0].name", "translations[1].name")));

            verifyNoInteractions(defaultWorkflowService);
        }

        @Test
        void createDefaultWorkflowState_shouldReturnBadRequestWithLanguages_whenATranslationIsMissing()
                throws Exception {
            when(defaultWorkflowService.createState(any()))
                    .thenThrow(InvalidWorkflowStateTranslationsException.missing(Set.of(Language.IT)));

            performWithPermissions(json(post(STATES), stateRequest()), TaskdulePermissions.DEFAULT_WORKFLOW_MANAGE)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errorCode")
                            .value(TaskduleExceptionCodes.Model.WorkflowState.TRANSLATIONS_MISSING))
                    .andExpect(jsonPath("$.params.languages").value("it"));
        }

        @Test
        void createDefaultWorkflowState_shouldReturnConflictWithValue_whenNameIsTaken() throws Exception {
            when(defaultWorkflowService.createState(any())).thenThrow(new WorkflowStateAlreadyExistsException("Done"));

            performWithPermissions(json(post(STATES), stateRequest()), TaskdulePermissions.DEFAULT_WORKFLOW_MANAGE)
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.errorCode").value(TaskduleExceptionCodes.Model.WorkflowState.ALREADY_EXISTS))
                    .andExpect(jsonPath("$.params.value").value("Done"));
        }
    }

    @Nested
    class UpdateDefaultWorkflowState {

        @Test
        void updateDefaultWorkflowState_shouldReturnOkWithTheState_whenRequestIsValid() throws Exception {
            DefaultWorkflowStateRequestDTO request = stateRequest();
            when(defaultWorkflowService.updateState(STATE_ID, request)).thenReturn(state());

            performWithPermissions(json(put(STATE, STATE_ID), request), TaskdulePermissions.DEFAULT_WORKFLOW_MANAGE)
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(STATE_ID));

            verify(defaultWorkflowService).updateState(STATE_ID, request);
        }

        @Test
        void updateDefaultWorkflowState_shouldReturnNotFound_whenStateDoesNotExist() throws Exception {
            when(defaultWorkflowService.updateState(eq(STATE_ID), any()))
                    .thenThrow(new WorkflowStateNotFoundException(STATE_ID));

            performWithPermissions(json(put(STATE, STATE_ID), stateRequest()),
                    TaskdulePermissions.DEFAULT_WORKFLOW_MANAGE)
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.errorCode").value(TaskduleExceptionCodes.Model.WorkflowState.NOT_FOUND));
        }
    }

    @Nested
    class DeleteDefaultWorkflowState {

        @Test
        void deleteDefaultWorkflowState_shouldReturnNoContent() throws Exception {
            performWithPermissions(delete(STATE, STATE_ID), TaskdulePermissions.DEFAULT_WORKFLOW_MANAGE)
                    .andExpect(status().isNoContent())
                    .andExpect(content().string(""));

            verify(defaultWorkflowService).deleteState(STATE_ID);
        }

        @Test
        void deleteDefaultWorkflowState_shouldReturnConflict_whenTheStateIsInitial() throws Exception {
            doThrow(InitialStateException.notDeletable()).when(defaultWorkflowService).deleteState(STATE_ID);

            performWithPermissions(delete(STATE, STATE_ID), TaskdulePermissions.DEFAULT_WORKFLOW_MANAGE)
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.errorCode")
                            .value(TaskduleExceptionCodes.Model.WorkflowState.INITIAL_NOT_DELETABLE));
        }
    }

    @Nested
    class ReorderDefaultWorkflowStates {

        @Test
        void reorderDefaultWorkflowStates_shouldReturnNoContent() throws Exception {
            WorkflowStateOrderRequestDTO request = new WorkflowStateOrderRequestDTO()
                    .stateIds(List.of(OTHER_STATE_ID, STATE_ID));

            performWithPermissions(json(put(ORDER), request), TaskdulePermissions.DEFAULT_WORKFLOW_MANAGE)
                    .andExpect(status().isNoContent())
                    .andExpect(content().string(""));

            verify(defaultWorkflowService).reorderStates(request);
        }

        @Test
        void reorderDefaultWorkflowStates_shouldReturnBadRequest_whenTheOrderDoesNotMatchTheStates()
                throws Exception {
            doThrow(new InvalidStateOrderException()).when(defaultWorkflowService).reorderStates(any());

            performWithPermissions(json(put(ORDER), new WorkflowStateOrderRequestDTO().stateIds(List.of())),
                    TaskdulePermissions.DEFAULT_WORKFLOW_MANAGE)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errorCode").value(TaskduleExceptionCodes.Model.WorkflowState.INVALID_ORDER));
        }
    }

    @Nested
    class UpdateDefaultWorkflowTransitions {

        @Test
        void updateDefaultWorkflowTransitions_shouldReturnNoContent() throws Exception {
            WorkflowTransitionsRequestDTO request = new WorkflowTransitionsRequestDTO()
                    .transitions(Set.of(transition()));

            performWithPermissions(json(put(TRANSITIONS), request), TaskdulePermissions.DEFAULT_WORKFLOW_MANAGE)
                    .andExpect(status().isNoContent())
                    .andExpect(content().string(""));

            verify(defaultWorkflowService).updateTransitions(request);
        }

        @Test
        void updateDefaultWorkflowTransitions_shouldReturnBadRequest_whenATransitionIsInvalid() throws Exception {
            doThrow(InvalidTransitionException.selfLoop()).when(defaultWorkflowService).updateTransitions(any());

            performWithPermissions(json(put(TRANSITIONS),
                            new WorkflowTransitionsRequestDTO().transitions(Set.of(transition()))),
                    TaskdulePermissions.DEFAULT_WORKFLOW_MANAGE)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errorCode")
                            .value(TaskduleExceptionCodes.Model.WorkflowTransition.SELF_LOOP));
        }
    }

    private MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, Object body) {
        return request.contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(body));
    }

    private static DefaultWorkflowResponseDTO workflow() {
        return new DefaultWorkflowResponseDTO().states(List.of(state())).transitions(List.of(transition()));
    }

    private static DefaultWorkflowStateResponseDTO state() {
        return new DefaultWorkflowStateResponseDTO()
                .id(STATE_ID)
                .translations(List.of(translation(LanguageDTO.EN, "To Do")))
                .initialState(true)
                .finalState(false);
    }

    private static WorkflowTransitionDTO transition() {
        return new WorkflowTransitionDTO().from(STATE_ID).to(OTHER_STATE_ID);
    }

    private static DefaultWorkflowStateRequestDTO stateRequest() {
        return new DefaultWorkflowStateRequestDTO()
                .translations(List.of(translation(LanguageDTO.EN, "Review"), translation(LanguageDTO.IT, "Revisione")))
                .initialState(false)
                .finalState(false);
    }

    private static DefaultWorkflowStateTranslationDTO translation(LanguageDTO language, String name) {
        return new DefaultWorkflowStateTranslationDTO().language(language).name(name);
    }
}
