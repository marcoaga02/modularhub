package com.marcoaga02.modularhub.modules.taskdule.api.controller;

import com.marcoaga02.modularhub.config.BaseApiIT;
import com.marcoaga02.modularhub.core.domain.model.Language;
import com.marcoaga02.modularhub.core.domain.model.User;
import com.marcoaga02.modularhub.core.domain.repository.UserRepository;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskAssigneeUpdateRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskCreateRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskDescriptionUpdateRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskNameUpdateRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskPositionUpdateRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskPriorityDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskPriorityUpdateRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskStateUpdateRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.TaskduleExceptionCodes;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.Project;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.ProjectRole;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.Task;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.TaskPriority;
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
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.MediaType;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import tools.jackson.databind.ObjectMapper;

import java.time.OffsetDateTime;
import java.util.List;

import static com.marcoaga02.modularhub.fixture.ProjectFixtures.member;
import static com.marcoaga02.modularhub.fixture.ProjectFixtures.project;
import static com.marcoaga02.modularhub.fixture.SecurityFixtures.authenticate;
import static com.marcoaga02.modularhub.fixture.TaskFixtures.assigned;
import static com.marcoaga02.modularhub.fixture.TaskFixtures.deleted;
import static com.marcoaga02.modularhub.fixture.TaskFixtures.task;
import static com.marcoaga02.modularhub.fixture.UserFixtures.user;
import static com.marcoaga02.modularhub.fixture.WorkflowFixtures.state;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class TaskApiIT extends BaseApiIT {

    private static final String TASKS = "/taskdule/projects/{projectUuid}/tasks";
    private static final String TASK = TASKS + "/{taskUuid}";
    private static final String CREATOR_IDENTITY_ID = "identity-creator";

    @Autowired
    private ProjectRepository projectRepository;

    @Autowired
    private WorkflowStateRepository workflowStateRepository;

    @Autowired
    private TaskRepository taskRepository;

    @Autowired
    private ProjectMemberRepository projectMemberRepository;

    @Autowired
    private ProjectRoleRepository projectRoleRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ObjectMapper objectMapper;

    private Project alpha;

    private WorkflowState backlog;

    private WorkflowState todo;

    private WorkflowState done;

    private User mario;

    private ProjectRole admin;

    private ProjectRole memberRole;

    @BeforeEach
    void setUp() {
        alpha = projectRepository.save(project("ALPHA"));
        backlog = state(alpha, "Backlog", 0);
        todo = state(alpha, "To Do", 1);
        todo.setInitialState(true);
        done = state(alpha, "Done", 2);
        done.setFinalState(true);
        todo.getTargets().add(done);
        workflowStateRepository.saveAll(List.of(backlog, todo, done));
        mario = userRepository.save(user("mario", Language.IT));
        admin = projectRoleRepository.findByCode("ADMIN").orElseThrow();
        memberRole = projectRoleRepository.findByTranslatedName(Language.EN, "Member").orElseThrow();
        projectMemberRepository.save(member(alpha, mario, memberRole));
        projectMemberRepository.save(member(alpha, userRepository.save(user("creator", Language.IT)), admin));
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
    class CreateTask {

        @Test
        void createTask_shouldAppendTheTaskInTheInitialStateWithTheNextKey() throws Exception {
            taskRepository.save(task(backlog, 1, "001000"));
            alpha.setLastTaskNumber(1);
            projectRepository.save(alpha);

            mockMvc.perform(json(post(TASKS, alpha.getUuid()), new TaskCreateRequestDTO().name(" Login page ")
                            .description("Sign in form").priority(TaskPriorityDTO.HIGH)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.key").value("ALPHA-2"))
                    .andExpect(jsonPath("$.name").value("Login page"))
                    .andExpect(jsonPath("$.description").value("Sign in form"))
                    .andExpect(jsonPath("$.priority").value("HIGH"))
                    .andExpect(jsonPath("$.state.id").value(todo.getUuid()))
                    .andExpect(jsonPath("$.state.name").value("To Do"));

            assertThat(taskRepository.findByProjectOrderByRank(alpha))
                    .extracting(Task::getNumber, Task::getRank, Task::getPriority, Task::getCreatedBy)
                    .containsExactly(
                            tuple(1, "001000", TaskPriority.MEDIUM, null),
                            tuple(2, "002000", TaskPriority.HIGH, CREATOR_IDENTITY_ID));
            assertThat(projectRepository.findByUuidAndDeletedOnIsNull(alpha.getUuid()).orElseThrow()
                    .getLastTaskNumber()).isEqualTo(2);
        }

        @Test
        void createTask_shouldUseMediumPriority_whenThePriorityIsMissing() throws Exception {
            mockMvc.perform(json(post(TASKS, alpha.getUuid()), new TaskCreateRequestDTO().name("Login page")))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.key").value("ALPHA-1"))
                    .andExpect(jsonPath("$.priority").value("MEDIUM"));
        }

        @Test
        void createTask_shouldAssignTheTaskToTheMember() throws Exception {
            mockMvc.perform(json(post(TASKS, alpha.getUuid()),
                            new TaskCreateRequestDTO().name("Login page").assigneeId(mario.getUuid())))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.assignee.userId").value(mario.getUuid()))
                    .andExpect(jsonPath("$.assignee.username").value("username-mario"));

            assertThat(taskRepository.findAll(Specification.unrestricted(), Sort.by("rank")))
                    .extracting(Task::getAssignee).containsExactly(mario);
        }

        @Test
        void createTask_shouldReturnBadRequestAndCreateNothing_whenTheAssigneeIsNotAMember() throws Exception {
            User luisa = userRepository.save(user("luisa", Language.IT));

            mockMvc.perform(json(post(TASKS, alpha.getUuid()),
                            new TaskCreateRequestDTO().name("Login page").assigneeId(luisa.getUuid())))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errorCode").value(TaskduleExceptionCodes.Model.Task.ASSIGNEE_NOT_MEMBER));

            assertThat(taskRepository.count()).isZero();
        }

        @Test
        void createTask_shouldReturnNotFound_whenTheProjectIsDeleted() throws Exception {
            alpha.setDeletedOn(OffsetDateTime.now());
            projectRepository.save(alpha);

            mockMvc.perform(json(post(TASKS, alpha.getUuid()), new TaskCreateRequestDTO().name("Login page")))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.errorCode").value(TaskduleExceptionCodes.Model.Project.NOT_FOUND));

            assertThat(taskRepository.count()).isZero();
        }
    }

    @Nested
    class GetProjectTasks {

        @Test
        void getProjectTasks_shouldReturnAllTheTasksOfTheProjectOrderedByRank() throws Exception {
            Project beta = projectRepository.save(project("BETA"));
            WorkflowState betaTodo = workflowStateRepository.save(state(beta, "To Do", 0));
            taskRepository.saveAll(List.of(task(todo, 1, "003000"), task(backlog, 2, "001000"),
                    task(betaTodo, 1, "000500"), task(todo, 3, "002000"), task(todo, 4, "001000i")));

            mockMvc.perform(get(TASKS, alpha.getUuid()).with(asCreator()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.tasks[*].key", contains("ALPHA-2", "ALPHA-4", "ALPHA-3", "ALPHA-1")))
                    .andExpect(jsonPath("$.tasks[*].state.name", contains("Backlog", "To Do", "To Do", "To Do")));
        }

        @Test
        void getProjectTasks_shouldReturnTheTasksThatMatchAllTheFiltersOrderedByRank() throws Exception {
            Task last = task(todo, 1, "Login page", TaskPriority.HIGH);
            last.setRank("009000");
            taskRepository.saveAll(List.of(last,
                    task(backlog, 2, "Login API", TaskPriority.LOW),
                    task(backlog, 3, "Login form", TaskPriority.MEDIUM),
                    task(backlog, 4, "Footer", TaskPriority.HIGH)));

            mockMvc.perform(get(TASKS, alpha.getUuid())
                            .queryParam("state", todo.getUuid(), backlog.getUuid())
                            .queryParam("priority", "HIGH", "LOW")
                            .queryParam("text", "login")
                            .with(asCreator()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.total").value(4))
                    .andExpect(jsonPath("$.tasks[*].key", contains("ALPHA-2", "ALPHA-1")));
        }

        @Test
        void getProjectTasks_shouldReturnTheTasksOfTheAssigneeAndTheUnassignedOnes() throws Exception {
            User luisa = userRepository.save(user("luisa", Language.IT));
            taskRepository.saveAll(List.of(assigned(task(todo, 1, "001000"), mario),
                    assigned(task(todo, 2, "002000"), luisa), task(todo, 3, "003000")));

            mockMvc.perform(get(TASKS, alpha.getUuid())
                            .queryParam("assignee", mario.getUuid())
                            .queryParam("unassigned", "true")
                            .with(asCreator()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.tasks[*].key", contains("ALPHA-1", "ALPHA-3")))
                    .andExpect(jsonPath("$.tasks[*].assignee.userId", contains(mario.getUuid())));
        }

        @Test
        void getProjectTasks_shouldReturnNotFound_whenTheProjectDoesNotExist() throws Exception {
            mockMvc.perform(get(TASKS, "unknown-uuid").with(asCreator()))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.errorCode").value(TaskduleExceptionCodes.Model.Project.NOT_FOUND));
        }
    }

    @Nested
    class GetTask {

        @Test
        void getTask_shouldReturnTheTaskWithItsAuthor() throws Exception {
            Task task = createdBy(mario);

            mockMvc.perform(get(TASK, alpha.getUuid(), task.getUuid()).with(as(mario)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(task.getUuid()))
                    .andExpect(jsonPath("$.key").value("ALPHA-1"))
                    .andExpect(jsonPath("$.createdOn").isNotEmpty())
                    .andExpect(jsonPath("$.createdBy.userId").value(mario.getUuid()));
        }

        @Test
        void getTask_shouldReturnNotFound_whenTheTaskIsDeletedOrInAnotherProject() throws Exception {
            WorkflowState betaTodo = workflowStateRepository.save(state(projectRepository.save(project("BETA")),
                    "To Do", 0));
            Task deleted = taskRepository.save(deleted(task(todo, 1, "001000")));
            Task ofBeta = taskRepository.save(task(betaTodo, 1, "001000"));

            for (Task task : List.of(deleted, ofBeta)) {
                mockMvc.perform(get(TASK, alpha.getUuid(), task.getUuid()).with(asCreator()))
                        .andExpect(status().isNotFound())
                        .andExpect(jsonPath("$.errorCode").value(TaskduleExceptionCodes.Model.Task.NOT_FOUND));
            }
        }
    }

    @Nested
    class UpdateTask {

        private Task task;

        private User luisa;

        @BeforeEach
        void setUp() {
            luisa = userRepository.save(user("luisa", Language.IT));
            projectMemberRepository.save(member(alpha, luisa, memberRole));
            task = createdBy(mario);
        }

        @Test
        void updateTaskName_shouldStoreTheNameAndReturnWhoChangedTheTaskAndWhen() throws Exception {
            OffsetDateTime previousUpdate = stored().getUpdatedOn();

            update("/name", new TaskNameUpdateRequestDTO().name(" Login "))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.name").value("Login"))
                    .andExpect(jsonPath("$.createdBy.userId").value(mario.getUuid()))
                    .andExpect(jsonPath("$.updatedBy.userId").value(luisa.getUuid()));

            assertThat(stored()).extracting(Task::getName, Task::getUpdatedBy)
                    .containsExactly("Login", luisa.getIdentityId());
            assertThat(stored().getUpdatedOn()).isAfter(previousUpdate);
        }

        @Test
        void updateTaskDescription_shouldStoreAndClearTheDescription() throws Exception {
            update("/description", new TaskDescriptionUpdateRequestDTO().description("Details"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.description").value("Details"));
            assertThat(stored().getDescription()).isEqualTo("Details");

            update("/description", new TaskDescriptionUpdateRequestDTO().description(""))
                    .andExpect(status().isOk());
            assertThat(stored().getDescription()).isNull();
        }

        @Test
        void updateTaskPriority_shouldStoreThePriority() throws Exception {
            update("/priority", new TaskPriorityUpdateRequestDTO().priority(TaskPriorityDTO.HIGHEST))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.priority").value("HIGHEST"));

            assertThat(stored().getPriority()).isEqualTo(TaskPriority.HIGHEST);
        }

        @Test
        void updateTaskState_shouldMoveTheTask_whenTheTransitionIsAllowed() throws Exception {
            update("/state", new TaskStateUpdateRequestDTO().stateId(done.getUuid()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.state.name").value("Done"));

            assertThat(stored().getState()).isEqualTo(done);
        }

        @Test
        void updateTaskState_shouldReturnConflictAndKeepTheState_whenTheTransitionIsNotAllowed() throws Exception {
            update("/state", new TaskStateUpdateRequestDTO().stateId(backlog.getUuid()))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.errorCode")
                            .value(TaskduleExceptionCodes.Model.Task.TRANSITION_NOT_ALLOWED));

            assertThat(stored().getState()).isEqualTo(todo);
        }

        @Test
        void updateTaskAssignee_shouldAssignAndUnassignTheTask() throws Exception {
            update("/assignee", new TaskAssigneeUpdateRequestDTO().assigneeId(mario.getUuid()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.assignee.userId").value(mario.getUuid()));
            assertThat(stored().getAssignee()).isEqualTo(mario);

            update("/assignee", new TaskAssigneeUpdateRequestDTO()).andExpect(status().isOk());
            assertThat(stored().getAssignee()).isNull();
        }

        @Test
        void updateTaskAssignee_shouldReturnBadRequest_whenTheUserIsNotAMember() throws Exception {
            User anna = userRepository.save(user("anna", Language.IT));

            update("/assignee", new TaskAssigneeUpdateRequestDTO().assigneeId(anna.getUuid()))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errorCode").value(TaskduleExceptionCodes.Model.Task.ASSIGNEE_NOT_MEMBER));

            assertThat(stored().getAssignee()).isNull();
        }

        private ResultActions update(String path, Object body) throws Exception {
            return mockMvc.perform(put(TASK + path, alpha.getUuid(), task.getUuid()).with(as(luisa))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(body)));
        }

        private Task stored() {
            return taskRepository.findAll(Specification.unrestricted(), Sort.by("rank")).getFirst();
        }
    }

    @Nested
    class UpdateTaskPosition {

        private Task first;

        private Task second;

        private Task third;

        @BeforeEach
        void setUp() {
            first = taskRepository.save(task(todo, 1, "001000"));
            second = taskRepository.save(task(todo, 2, "002000"));
            taskRepository.save(deleted(task(todo, 3, "002001")));
            third = taskRepository.save(task(todo, 4, "003000"));
        }

        @Test
        void updateTaskPosition_shouldMoveTheTaskAfterThePreviousOneAndThenToTheTop() throws Exception {
            move(first, second.getUuid()).andExpect(status().isNoContent());
            expectOrder("ALPHA-2", "ALPHA-1", "ALPHA-4");

            move(third, null).andExpect(status().isNoContent());
            expectOrder("ALPHA-4", "ALPHA-2", "ALPHA-1");

            assertThat(taskRepository.findByProjectOrderByRank(alpha)).extracting(Task::getRank)
                    .doesNotHaveDuplicates();
        }

        @Test
        void updateTaskPosition_shouldNotCountAsAChangeOfTheTask() throws Exception {
            Task before = stored(first);

            move(first, third.getUuid()).andExpect(status().isNoContent());

            assertThat(stored(first)).extracting(Task::getUpdatedOn, Task::getUpdatedBy)
                    .containsExactly(before.getUpdatedOn(), before.getUpdatedBy());
        }

        @Test
        void updateTaskPosition_shouldRebalanceTheProject_whenThereIsNoRoomLeft() throws Exception {
            taskRepository.save(task(todo, 5, "001000000001"));

            move(third, first.getUuid()).andExpect(status().isNoContent());

            expectOrder("ALPHA-1", "ALPHA-4", "ALPHA-5", "ALPHA-2");
            assertThat(taskRepository.findByProjectOrderByRank(alpha)).extracting(Task::getRank)
                    .containsExactly("001000", "002000", "003000", "004000", "005000");
        }

        @Test
        void updateTaskPosition_shouldReturnNotFoundAndKeepTheOrder_whenThePreviousTaskIsUnknown() throws Exception {
            move(first, "unknown-id")
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.errorCode").value(TaskduleExceptionCodes.Model.Task.NOT_FOUND));

            expectOrder("ALPHA-1", "ALPHA-2", "ALPHA-4");
        }

        private ResultActions move(Task task, String afterTaskUuid) throws Exception {
            return mockMvc.perform(put(TASK + "/position", alpha.getUuid(), task.getUuid()).with(as(mario))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(
                            new TaskPositionUpdateRequestDTO().afterTaskId(afterTaskUuid))));
        }

        private void expectOrder(String... keys) throws Exception {
            mockMvc.perform(get(TASKS, alpha.getUuid()).with(as(mario)))
                    .andExpect(jsonPath("$.tasks[*].key", contains(keys)));
        }

        private Task stored(Task task) {
            return taskRepository.findById(task.getId()).orElseThrow();
        }
    }

    @Nested
    class DeleteTask {

        private Task task;

        private User luisa;

        @BeforeEach
        void setUp() {
            luisa = userRepository.save(user("luisa", Language.IT));
            task = createdBy(mario);
            taskRepository.save(task(todo, 2, "002000"));
        }

        @Test
        void deleteTask_shouldRemoveTheTaskFromTheListAndTheCounts_whenTheRoleHasThePermission() throws Exception {
            projectMemberRepository.save(member(alpha, luisa, admin));

            mockMvc.perform(delete(TASK, alpha.getUuid(), task.getUuid()).with(as(luisa)))
                    .andExpect(status().isNoContent());

            mockMvc.perform(get(TASKS, alpha.getUuid()).with(as(luisa)))
                    .andExpect(jsonPath("$.total").value(1))
                    .andExpect(jsonPath("$.tasks[*].key", contains("ALPHA-2")));
            mockMvc.perform(get("/taskdule/projects/{projectUuid}/workflow", alpha.getUuid()).with(as(luisa)))
                    .andExpect(jsonPath("$.states[*].taskCount", contains(0, 1, 0)));
            assertThat(taskRepository.findById(task.getId()).orElseThrow().getDeletedBy())
                    .isEqualTo(luisa.getIdentityId());
        }

        @Test
        void deleteTask_shouldReturnForbiddenAndKeepTheTask_whenTheRoleOfItsAuthorLacksThePermission() throws Exception {
            mockMvc.perform(delete(TASK, alpha.getUuid(), task.getUuid()).with(as(mario)))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.errorCode").value(TaskduleExceptionCodes.Model.Project.PERMISSION_REQUIRED));

            assertThat(taskRepository.findById(task.getId()).orElseThrow().getDeletedOn()).isNull();
        }
    }

    private Task createdBy(User author) {
        authenticate(author.getIdentityId());
        try {
            return taskRepository.save(task(todo, 1, "001000"));
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    private RequestPostProcessor as(User user) {
        return jwtOf(user.getIdentityId(), TaskdulePermissions.PROJECT_READ);
    }

    private RequestPostProcessor asCreator() {
        return jwtOf(CREATOR_IDENTITY_ID, TaskdulePermissions.PROJECT_READ);
    }

    private MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, Object body) {
        return request.with(asCreator())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body));
    }
}
