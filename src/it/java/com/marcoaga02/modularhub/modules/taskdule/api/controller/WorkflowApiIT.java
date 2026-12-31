package com.marcoaga02.modularhub.modules.taskdule.api.controller;

import com.marcoaga02.modularhub.config.BaseApiIT;
import com.marcoaga02.modularhub.core.config.PermissionAuthoritiesConverter;
import com.marcoaga02.modularhub.core.domain.model.Language;
import com.marcoaga02.modularhub.core.domain.model.User;
import com.marcoaga02.modularhub.core.domain.repository.RoleRepository;
import com.marcoaga02.modularhub.core.domain.repository.UserRepository;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.WorkflowStateOrderRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.WorkflowStateRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.WorkflowTransitionDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.WorkflowTransitionsRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.TaskduleExceptionCodes;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.Project;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.ProjectRole;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.Task;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.WorkflowState;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.ProjectMemberRepository;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.ProjectRepository;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.ProjectRoleRepository;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.TaskRepository;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.WorkflowStateRepository;
import com.marcoaga02.modularhub.modules.taskdule.util.constant.TaskdulePermissions;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import tools.jackson.databind.ObjectMapper;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.IntStream;

import static com.marcoaga02.modularhub.fixture.ProjectFixtures.member;
import static com.marcoaga02.modularhub.fixture.ProjectFixtures.project;
import static com.marcoaga02.modularhub.fixture.TaskFixtures.deleted;
import static com.marcoaga02.modularhub.fixture.TaskFixtures.task;
import static com.marcoaga02.modularhub.fixture.WorkflowFixtures.state;
import static com.marcoaga02.modularhub.fixture.UserFixtures.user;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class WorkflowApiIT extends BaseApiIT {

    private static final String WORKFLOW = "/taskdule/projects/{projectUuid}/workflow";
    private static final String STATES = WORKFLOW + "/states";
    private static final String STATE = STATES + "/{stateUuid}";
    private static final String ORDER = STATES + "/order";
    private static final String TRANSITIONS = WORKFLOW + "/transitions";
    private static final int CONCURRENT_STATES = 10;
    private static final String MANAGER_IDENTITY_ID = "identity-workflow-manager";

    @Autowired
    private ProjectRepository projectRepository;

    @Autowired
    private WorkflowStateRepository workflowStateRepository;

    @Autowired
    private TaskRepository taskRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ProjectRoleRepository projectRoleRepository;

    @Autowired
    private ProjectMemberRepository projectMemberRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private PermissionAuthoritiesConverter permissionAuthoritiesConverter;

    @Autowired
    private ObjectMapper objectMapper;

    private Project alpha;

    private WorkflowState todo;

    private WorkflowState progress;

    private WorkflowState done;

    private ProjectRole admin;

    private User workflowManager;

    @BeforeEach
    void setUp() {
        alpha = projectRepository.save(project("ALPHA"));
        todo = state(alpha, "To Do", 0);
        progress = state(alpha, "In Progress", 1);
        done = state(alpha, "Done", 2);
        todo.setInitialState(true);
        done.setFinalState(true);
        todo.getTargets().add(progress);
        progress.getTargets().addAll(List.of(todo, done));
        done.getTargets().add(progress);
        workflowStateRepository.saveAll(List.of(todo, progress, done));
        admin = projectRoleRepository.findByCode("ADMIN").orElseThrow();
        workflowManager = userRepository.save(user("workflow-manager", Language.IT));
        projectMemberRepository.save(member(alpha, workflowManager, admin));
    }

    @AfterEach
    void cleanUp() {
        taskRepository.deleteAll();
        projectMemberRepository.deleteAll();
        workflowStateRepository.deleteAll();
        projectRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Nested
    class Security {

        @Test
        void createWorkflowState_shouldReturnCreated_whenPermissionComesFromTheTaskduleSystemRole() throws Exception {
            User manager = user("manager", Language.IT);
            manager.getRoles().add(roleRepository.findByCode(TaskdulePermissions.NAMESPACE).orElseThrow());
            userRepository.save(manager);
            projectMemberRepository.save(member(alpha, manager, admin));

            mockMvc.perform(post(STATES, alpha.getUuid())
                            .with(SecurityMockMvcRequestPostProcessors.jwt()
                                    .jwt(jwt -> jwt.subject(manager.getIdentityId()))
                                    .authorities(permissionAuthoritiesConverter))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(stateRequest("Review", false, false))))
                    .andExpect(status().isCreated());
        }
    }

    @Nested
    class GetWorkflow {

        @Test
        void getWorkflow_shouldReturnTheStatesInOrderWithTheirTaskCountsAndTransitions() throws Exception {
            taskRepository.saveAll(List.of(task(done, 1, "001000"), task(done, 2, "002000"), task(todo, 3, "003000")));

            mockMvc.perform(get(WORKFLOW, alpha.getUuid()).with(asManager()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.states[*].name", contains("To Do", "In Progress", "Done")))
                    .andExpect(jsonPath("$.states[*].initialState", contains(true, false, false)))
                    .andExpect(jsonPath("$.states[*].finalState", contains(false, false, true)))
                    .andExpect(jsonPath("$.states[*].taskCount", contains(1, 0, 2)))
                    .andExpect(jsonPath("$.transitions[*].from",
                            contains(todo.getUuid(), progress.getUuid(), progress.getUuid(), done.getUuid())))
                    .andExpect(jsonPath("$.transitions[*].to",
                            contains(progress.getUuid(), todo.getUuid(), done.getUuid(), progress.getUuid())));
        }

        @Test
        void getWorkflow_shouldReturnNotFound_whenTheProjectIsDeleted() throws Exception {
            alpha.setDeletedOn(OffsetDateTime.now());
            projectRepository.save(alpha);

            mockMvc.perform(get(WORKFLOW, alpha.getUuid()).with(asManager()))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.errorCode").value(TaskduleExceptionCodes.Model.Project.NOT_FOUND));
        }
    }

    @Nested
    class CreateWorkflowState {

        @Test
        void createWorkflowState_shouldAppendTheStateAndMoveTheInitialFlag() throws Exception {
            mockMvc.perform(json(post(STATES, alpha.getUuid()), stateRequest(" Backlog ", true, false)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.name").value("Backlog"))
                    .andExpect(jsonPath("$.initialState").value(true))
                    .andExpect(jsonPath("$.taskCount").value(0));

            assertThat(storedStates())
                    .extracting(WorkflowState::getName, WorkflowState::getPosition, WorkflowState::isInitialState)
                    .containsExactly(
                            tuple("To Do", 0, false),
                            tuple("In Progress", 1, false),
                            tuple("Done", 2, false),
                            tuple("Backlog", 3, true));
        }

        @Test
        void createWorkflowState_shouldGiveDistinctPositions_whenStatesAreCreatedConcurrently() throws Exception {
            List<Callable<Integer>> creations = IntStream.range(0, CONCURRENT_STATES)
                    .<Callable<Integer>>mapToObj(index -> () -> create("State " + index))
                    .toList();

            try (ExecutorService executor = Executors.newFixedThreadPool(CONCURRENT_STATES)) {
                for (Future<Integer> result : executor.invokeAll(creations)) {
                    assertThat(result.get()).isEqualTo(201);
                }
            }

            assertThat(storedStates()).extracting(WorkflowState::getPosition)
                    .containsExactlyElementsOf(IntStream.range(0, 3 + CONCURRENT_STATES).boxed().toList());
        }

        @Test
        void createWorkflowState_shouldReturnConflict_whenTheNameDiffersOnlyByCase() throws Exception {
            mockMvc.perform(json(post(STATES, alpha.getUuid()), stateRequest("DONE", false, false)))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.errorCode").value(TaskduleExceptionCodes.Model.WorkflowState.ALREADY_EXISTS));

            assertThat(storedStates()).hasSize(3);
        }

        private int create(String name) throws Exception {
            return mockMvc.perform(json(post(STATES, alpha.getUuid()), stateRequest(name, false, false)))
                    .andReturn().getResponse().getStatus();
        }
    }

    @Nested
    class UpdateWorkflowState {

        @Test
        void updateWorkflowState_shouldPersistTheNameAndTheFlagsAndReturnTheTaskCount() throws Exception {
            taskRepository.save(task(progress, 1, "001000"));

            mockMvc.perform(json(put(STATE, alpha.getUuid(), progress.getUuid()), stateRequest("Review", false, true)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(progress.getUuid()))
                    .andExpect(jsonPath("$.name").value("Review"))
                    .andExpect(jsonPath("$.finalState").value(true))
                    .andExpect(jsonPath("$.taskCount").value(1));

            assertThat(storedStates())
                    .extracting(WorkflowState::getName, WorkflowState::isFinalState)
                    .containsExactly(tuple("To Do", false), tuple("Review", true), tuple("Done", true));
        }

        @Test
        void updateWorkflowState_shouldReturnConflict_whenTheLastFinalStateLosesItsFlag() throws Exception {
            mockMvc.perform(json(put(STATE, alpha.getUuid(), done.getUuid()), stateRequest("Done", false, false)))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.errorCode").value(TaskduleExceptionCodes.Model.WorkflowState.LAST_FINAL));

            assertThat(storedStates().getLast().isFinalState()).isTrue();
        }

        @Test
        void updateWorkflowState_shouldReturnNotFound_whenTheStateBelongsToAnotherProject() throws Exception {
            Project beta = projectRepository.save(project("BETA"));
            projectMemberRepository.save(member(beta, workflowManager, admin));

            mockMvc.perform(json(put(STATE, beta.getUuid(), progress.getUuid()), stateRequest("Review", false, false)))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.errorCode").value(TaskduleExceptionCodes.Model.WorkflowState.NOT_FOUND));
        }
    }

    @Nested
    class DeleteWorkflowState {

        @Test
        void deleteWorkflowState_shouldDeleteTheStateWithItsTransitions() throws Exception {
            mockMvc.perform(delete(STATE, alpha.getUuid(), progress.getUuid()).with(asManager()))
                    .andExpect(status().isNoContent());

            assertThat(storedStates())
                    .extracting(WorkflowState::getName, state -> state.getTargets().size())
                    .containsExactly(tuple("To Do", 0), tuple("Done", 0));
        }

        @Test
        void deleteWorkflowState_shouldReturnConflict_whenTheStateIsInitial() throws Exception {
            mockMvc.perform(delete(STATE, alpha.getUuid(), todo.getUuid()).with(asManager()))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.errorCode")
                            .value(TaskduleExceptionCodes.Model.WorkflowState.INITIAL_NOT_DELETABLE));

            assertThat(storedStates()).hasSize(3);
        }

        @Test
        void deleteWorkflowState_shouldMoveTheTasksToTheTargetStateKeepingTheirRank() throws Exception {
            taskRepository.saveAll(List.of(task(progress, 1, "001000"), task(todo, 2, "002000"),
                    task(progress, 3, "003000")));

            mockMvc.perform(delete(STATE, alpha.getUuid(), progress.getUuid())
                            .param("targetStateUuid", done.getUuid())
                            .with(asManager()))
                    .andExpect(status().isNoContent());

            assertThat(storedStates()).extracting(WorkflowState::getName).containsExactly("To Do", "Done");
            assertThat(storedTasks())
                    .extracting(Task::getNumber, task -> task.getState().getName(), Task::getRank)
                    .containsExactly(
                            tuple(1, "Done", "001000"),
                            tuple(2, "To Do", "002000"),
                            tuple(3, "Done", "003000"));
        }

        @Test
        void deleteWorkflowState_shouldMoveTheDeletedTasksToTheInitialState_whenTheStateHasNoOtherTasks()
                throws Exception {
            taskRepository.save(deleted(task(progress, 1, "001000")));

            mockMvc.perform(delete(STATE, alpha.getUuid(), progress.getUuid()).with(asManager()))
                    .andExpect(status().isNoContent());

            assertThat(storedStates()).extracting(WorkflowState::getName).containsExactly("To Do", "Done");
            assertThat(storedTasks()).extracting(task -> task.getState().getName()).containsExactly("To Do");
        }

        @Test
        void deleteWorkflowState_shouldReturnBadRequestAndKeepTheState_whenTheStateHasTasksAndNoTargetIsGiven()
                throws Exception {
            taskRepository.save(task(progress, 1, "001000"));

            mockMvc.perform(delete(STATE, alpha.getUuid(), progress.getUuid()).with(asManager()))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errorCode")
                            .value(TaskduleExceptionCodes.Model.WorkflowState.TARGET_REQUIRED));

            assertThat(storedStates()).hasSize(3);
            assertThat(storedStates().get(1).getTargets()).hasSize(2);
        }

        @Test
        void deleteWorkflowState_shouldReturnBadRequest_whenTheTargetStateBelongsToAnotherProject() throws Exception {
            Project beta = projectRepository.save(project("BETA"));
            WorkflowState betaState = workflowStateRepository.save(state(beta, "To Do", 0));
            taskRepository.save(task(progress, 1, "001000"));

            mockMvc.perform(delete(STATE, alpha.getUuid(), progress.getUuid())
                            .param("targetStateUuid", betaState.getUuid())
                            .with(asManager()))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errorCode")
                            .value(TaskduleExceptionCodes.Model.WorkflowState.TARGET_INVALID));

            assertThat(storedTasks().getFirst().getState().getName())
                    .isEqualTo("In Progress");
        }
    }

    @Nested
    class ReorderWorkflowStates {

        @Test
        void reorderWorkflowStates_shouldPersistTheNewOrder() throws Exception {
            WorkflowStateOrderRequestDTO request = new WorkflowStateOrderRequestDTO()
                    .stateIds(List.of(done.getUuid(), todo.getUuid(), progress.getUuid()));

            mockMvc.perform(json(put(ORDER, alpha.getUuid()), request))
                    .andExpect(status().isNoContent());

            assertThat(storedStates()).extracting(WorkflowState::getName)
                    .containsExactly("Done", "To Do", "In Progress");
        }
    }

    @Nested
    class UpdateWorkflowTransitions {

        @Test
        void updateWorkflowTransitions_shouldReplaceTheStoredTransitions() throws Exception {
            WorkflowTransitionsRequestDTO request = new WorkflowTransitionsRequestDTO().transitions(Set.of(
                    new WorkflowTransitionDTO().from(todo.getUuid()).to(done.getUuid())));

            mockMvc.perform(json(put(TRANSITIONS, alpha.getUuid()), request))
                    .andExpect(status().isNoContent());

            assertThat(storedStates())
                    .extracting(WorkflowState::getName,
                            state -> state.getTargets().stream().map(WorkflowState::getName).toList())
                    .containsExactly(
                            tuple("To Do", List.of("Done")),
                            tuple("In Progress", List.of()),
                            tuple("Done", List.of()));
        }

        @Test
        void updateWorkflowTransitions_shouldStoreARepeatedTransitionOnce() throws Exception {
            String transition = "{\"from\":\"%s\",\"to\":\"%s\"}".formatted(todo.getUuid(), done.getUuid());

            mockMvc.perform(put(TRANSITIONS, alpha.getUuid()).with(asManager())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"transitions\":[%s,%s]}".formatted(transition, transition)))
                    .andExpect(status().isNoContent());

            assertThat(storedStates().getFirst().getTargets()).extracting(WorkflowState::getName)
                    .containsExactly("Done");
        }
    }

    private List<WorkflowState> storedStates() {
        return workflowStateRepository.findByProjectOrderByPosition(alpha);
    }

    private List<Task> storedTasks() {
        return taskRepository.findByProjectOrderByRank(alpha);
    }

    private RequestPostProcessor asManager() {
        return jwtOf(MANAGER_IDENTITY_ID, TaskdulePermissions.PROJECT_READ);
    }

    private MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, Object body) {
        return request.with(asManager())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body));
    }

    private static WorkflowStateRequestDTO stateRequest(String name, boolean initialState, boolean finalState) {
        return new WorkflowStateRequestDTO().name(name).initialState(initialState).finalState(finalState);
    }
}
