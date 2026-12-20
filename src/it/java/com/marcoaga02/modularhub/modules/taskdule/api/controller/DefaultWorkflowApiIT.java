package com.marcoaga02.modularhub.modules.taskdule.api.controller;

import com.marcoaga02.modularhub.config.BaseApiIT;
import com.marcoaga02.modularhub.core.api.dto.LanguageDTO;
import com.marcoaga02.modularhub.core.api.exception.CoreExceptionCodes;
import com.marcoaga02.modularhub.core.domain.model.Language;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.DefaultWorkflowStateRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.DefaultWorkflowStateTranslationDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.WorkflowStateOrderRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.WorkflowTransitionDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.WorkflowTransitionsRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.TaskduleExceptionCodes;
import com.marcoaga02.modularhub.modules.taskdule.config.DefaultWorkflowInitializer;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.DefaultWorkflowState;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.Project;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.WorkflowState;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.DefaultWorkflowStateRepository;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.ProjectRepository;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.WorkflowStateRepository;
import com.marcoaga02.modularhub.modules.taskdule.domain.service.WorkflowService;
import com.marcoaga02.modularhub.modules.taskdule.util.constant.TaskdulePermissions;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Set;

import static com.marcoaga02.modularhub.fixture.ProjectFixtures.project;
import static com.marcoaga02.modularhub.fixture.WorkflowFixtures.defaultState;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class DefaultWorkflowApiIT extends BaseApiIT {

    private static final String WORKFLOW = "/taskdule/default-workflow";
    private static final String STATES = WORKFLOW + "/states";
    private static final String STATE = STATES + "/{stateUuid}";
    private static final String ORDER = STATES + "/order";
    private static final String TRANSITIONS = WORKFLOW + "/transitions";
    private static final String MANAGER_IDENTITY_ID = "manager-identity-id";

    @Autowired
    private DefaultWorkflowStateRepository defaultWorkflowStateRepository;

    @Autowired
    private DefaultWorkflowInitializer defaultWorkflowInitializer;

    @Autowired
    private ProjectRepository projectRepository;

    @Autowired
    private WorkflowStateRepository workflowStateRepository;

    @Autowired
    private WorkflowService workflowService;

    @Autowired
    private ObjectMapper objectMapper;

    private DefaultWorkflowState todo;

    private DefaultWorkflowState progress;

    private DefaultWorkflowState done;

    @BeforeEach
    void setUp() {
        defaultWorkflowStateRepository.deleteAll();
        todo = defaultState(0, "To Do", "Da fare");
        progress = defaultState(1, "In Progress", "In corso");
        done = defaultState(2, "Done", "Completato");
        todo.setInitialState(true);
        done.setFinalState(true);
        todo.getTargets().add(progress);
        progress.getTargets().addAll(List.of(todo, done));
        done.getTargets().add(progress);
        defaultWorkflowStateRepository.saveAll(List.of(todo, progress, done));
    }

    @AfterEach
    void restoreTheInitialDefaultWorkflow() {
        workflowStateRepository.deleteAll();
        projectRepository.deleteAll();
        defaultWorkflowStateRepository.deleteAll();
        defaultWorkflowInitializer.run(new DefaultApplicationArguments());
    }

    @Nested
    class Security {

        @Test
        void getDefaultWorkflow_shouldReturnOk_whenUserHasOnlyTheProjectReadPermission() throws Exception {
            mockMvc.perform(get(WORKFLOW).with(jwtOf(MANAGER_IDENTITY_ID, TaskdulePermissions.PROJECT_READ)))
                    .andExpect(status().isOk());
        }

        @Test
        void createDefaultWorkflowState_shouldReturnForbiddenAndKeepTheDefault_whenUserManagesOnlyProjectWorkflows()
                throws Exception {
            mockMvc.perform(post(STATES)
                            .with(jwtOf(MANAGER_IDENTITY_ID, TaskdulePermissions.PROJECT_WORKFLOW_MANAGE))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(
                                    stateRequest("Review", "Revisione", false, false))))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.errorCode").value(CoreExceptionCodes.Access.DENIED));

            assertThat(storedStates()).hasSize(3);
        }
    }

    @Nested
    class GetDefaultWorkflow {

        @Test
        void getDefaultWorkflow_shouldReturnTheStatesInOrderWithTheirTransitions() throws Exception {
            mockMvc.perform(get(WORKFLOW).with(asManager()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.states[*].id", contains(todo.getUuid(), progress.getUuid(), done.getUuid())))
                    .andExpect(jsonPath("$.states[0].translations.length()").value(Language.values().length))
                    .andExpect(jsonPath("$.states[*].initialState", contains(true, false, false)))
                    .andExpect(jsonPath("$.states[*].finalState", contains(false, false, true)))
                    .andExpect(jsonPath("$.transitions[*].from",
                            contains(todo.getUuid(), progress.getUuid(), progress.getUuid(), done.getUuid())))
                    .andExpect(jsonPath("$.transitions[*].to",
                            contains(progress.getUuid(), todo.getUuid(), done.getUuid(), progress.getUuid())));
        }
    }

    @Nested
    class CreateDefaultWorkflowState {

        @Test
        void createDefaultWorkflowState_shouldAppendTheStateWithItsNames() throws Exception {
            mockMvc.perform(json(post(STATES), stateRequest(" Review ", " Revisione ", false, true)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.finalState").value(true));

            assertThat(storedStates())
                    .extracting(state -> state.getName(Language.EN), state -> state.getName(Language.IT),
                            DefaultWorkflowState::getPosition)
                    .containsExactly(
                            tuple("To Do", "Da fare", 0),
                            tuple("In Progress", "In corso", 1),
                            tuple("Done", "Completato", 2),
                            tuple("Review", "Revisione", 3));
        }

        @Test
        void createDefaultWorkflowState_shouldReturnConflict_whenTheNameIsTakenInOneLanguage() throws Exception {
            mockMvc.perform(json(post(STATES), stateRequest("Review", "COMPLETATO", false, false)))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.errorCode").value(TaskduleExceptionCodes.Model.WorkflowState.ALREADY_EXISTS))
                    .andExpect(jsonPath("$.params.value").value("COMPLETATO"));

            assertThat(storedStates()).hasSize(3);
        }

        @Test
        void createDefaultWorkflowState_shouldReturnBadRequest_whenALanguageIsMissing() throws Exception {
            DefaultWorkflowStateRequestDTO request = stateRequest("Review", "Revisione", false, false)
                    .translations(List.of(translation(LanguageDTO.EN, "Review")));

            mockMvc.perform(json(post(STATES), request))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errorCode")
                            .value(TaskduleExceptionCodes.Model.WorkflowState.TRANSLATIONS_MISSING))
                    .andExpect(jsonPath("$.params.languages").value("it"));

            assertThat(storedStates()).hasSize(3);
        }
    }

    @Nested
    class UpdateDefaultWorkflowState {

        @Test
        void updateDefaultWorkflowState_shouldRenameTheStateAndMoveTheInitialFlag() throws Exception {
            mockMvc.perform(json(put(STATE, progress.getUuid()), stateRequest("Doing", "In lavorazione", true, false)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.initialState").value(true));

            assertThat(storedStates())
                    .extracting(state -> state.getName(Language.EN), state -> state.getName(Language.IT),
                            DefaultWorkflowState::isInitialState)
                    .containsExactly(
                            tuple("To Do", "Da fare", false),
                            tuple("Doing", "In lavorazione", true),
                            tuple("Done", "Completato", false));
        }

        @Test
        void updateDefaultWorkflowState_shouldReturnConflict_whenTheLastFinalStateLosesItsFlag() throws Exception {
            mockMvc.perform(json(put(STATE, done.getUuid()), stateRequest("Done", "Completato", false, false)))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.errorCode").value(TaskduleExceptionCodes.Model.WorkflowState.LAST_FINAL));

            assertThat(storedStates().getLast().isFinalState()).isTrue();
        }
    }

    @Nested
    class DeleteDefaultWorkflowState {

        @Test
        void deleteDefaultWorkflowState_shouldDeleteTheStateWithItsTransitions() throws Exception {
            mockMvc.perform(delete(STATE, progress.getUuid()).with(asManager()))
                    .andExpect(status().isNoContent());

            assertThat(storedStates())
                    .extracting(state -> state.getName(Language.EN), state -> state.getTargets().size())
                    .containsExactly(tuple("To Do", 0), tuple("Done", 0));
        }

        @Test
        void deleteDefaultWorkflowState_shouldReturnConflict_whenTheStateIsInitial() throws Exception {
            mockMvc.perform(delete(STATE, todo.getUuid()).with(asManager()))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.errorCode")
                            .value(TaskduleExceptionCodes.Model.WorkflowState.INITIAL_NOT_DELETABLE));

            assertThat(storedStates()).hasSize(3);
        }
    }

    @Nested
    class ReorderAndTransitions {

        @Test
        void reorderDefaultWorkflowStates_shouldStoreTheNewOrder() throws Exception {
            WorkflowStateOrderRequestDTO request = new WorkflowStateOrderRequestDTO()
                    .stateIds(List.of(done.getUuid(), todo.getUuid(), progress.getUuid()));

            mockMvc.perform(json(put(ORDER), request))
                    .andExpect(status().isNoContent());

            assertThat(storedStates()).extracting(state -> state.getName(Language.EN))
                    .containsExactly("Done", "To Do", "In Progress");
        }

        @Test
        void updateDefaultWorkflowTransitions_shouldReplaceAllTheTransitions() throws Exception {
            WorkflowTransitionsRequestDTO request = new WorkflowTransitionsRequestDTO()
                    .transitions(Set.of(new WorkflowTransitionDTO().from(todo.getUuid()).to(done.getUuid())));

            mockMvc.perform(json(put(TRANSITIONS), request))
                    .andExpect(status().isNoContent());

            assertThat(storedStates())
                    .extracting(state -> state.getName(Language.EN),
                            state -> state.getTargets().stream().map(target -> target.getName(Language.EN)).toList())
                    .containsExactly(
                            tuple("To Do", List.of("Done")),
                            tuple("In Progress", List.of()),
                            tuple("Done", List.of()));
        }
    }

    @Nested
    class Projects {

        @Test
        void copyDefaultWorkflow_shouldCopyTheChangedDefaultIntoNewProjectsAndLeaveTheExistingOnesUnchanged()
                throws Exception {
            Project existing = projectRepository.save(project("ALPHA"));
            workflowService.copyDefaultWorkflow(existing, Language.IT);

            mockMvc.perform(json(put(STATE, progress.getUuid()), stateRequest("Doing", "In lavorazione", false, false)))
                    .andExpect(status().isOk());
            mockMvc.perform(json(post(STATES), stateRequest("Review", "Revisione", false, false)))
                    .andExpect(status().isCreated());

            Project created = projectRepository.save(project("BETA"));
            workflowService.copyDefaultWorkflow(created, Language.IT);

            assertThat(workflowStateRepository.findByProjectOrderByPosition(existing))
                    .extracting(WorkflowState::getName)
                    .containsExactly("Da fare", "In corso", "Completato");
            assertThat(workflowStateRepository.findByProjectOrderByPosition(created))
                    .extracting(WorkflowState::getName)
                    .containsExactly("Da fare", "In lavorazione", "Completato", "Revisione");
        }
    }

    private List<DefaultWorkflowState> storedStates() {
        return defaultWorkflowStateRepository.findAllByOrderByPosition();
    }

    private RequestPostProcessor asManager() {
        return jwtOf(MANAGER_IDENTITY_ID, TaskdulePermissions.DEFAULT_WORKFLOW_MANAGE);
    }

    private MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, Object body) {
        return request.with(asManager())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body));
    }

    private static DefaultWorkflowStateRequestDTO stateRequest(String englishName, String italianName,
                                                               boolean initialState, boolean finalState) {
        return new DefaultWorkflowStateRequestDTO()
                .translations(List.of(translation(LanguageDTO.EN, englishName),
                        translation(LanguageDTO.IT, italianName)))
                .initialState(initialState)
                .finalState(finalState);
    }

    private static DefaultWorkflowStateTranslationDTO translation(LanguageDTO language, String name) {
        return new DefaultWorkflowStateTranslationDTO().language(language).name(name);
    }
}
