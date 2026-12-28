package com.marcoaga02.modularhub.modules.taskdule.api.controller;

import com.marcoaga02.modularhub.config.BaseApiIT;
import com.marcoaga02.modularhub.core.domain.model.Language;
import com.marcoaga02.modularhub.core.domain.model.User;
import com.marcoaga02.modularhub.core.domain.repository.UserRepository;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskCreateRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskPriorityDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.TaskduleExceptionCodes;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.Project;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.ProjectRole;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.Task;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.TaskPriority;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.WorkflowState;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.ProjectMemberRepository;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.ProjectRepository;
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
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import tools.jackson.databind.ObjectMapper;

import java.time.OffsetDateTime;
import java.util.List;

import static com.marcoaga02.modularhub.fixture.ProjectFixtures.member;
import static com.marcoaga02.modularhub.fixture.ProjectFixtures.project;
import static com.marcoaga02.modularhub.fixture.TaskFixtures.assigned;
import static com.marcoaga02.modularhub.fixture.TaskFixtures.task;
import static com.marcoaga02.modularhub.fixture.UserFixtures.user;
import static com.marcoaga02.modularhub.fixture.WorkflowFixtures.state;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class TaskApiIT extends BaseApiIT {

    private static final String TASKS = "/taskdule/projects/{uuid}/tasks";
    private static final String CREATOR_IDENTITY_ID = "creator-identity-id";

    @Autowired
    private ProjectRepository projectRepository;

    @Autowired
    private WorkflowStateRepository workflowStateRepository;

    @Autowired
    private TaskRepository taskRepository;

    @Autowired
    private ProjectMemberRepository projectMemberRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ObjectMapper objectMapper;

    private Project alpha;

    private WorkflowState backlog;

    private WorkflowState todo;

    private User mario;

    @BeforeEach
    void setUp() {
        alpha = projectRepository.save(project("ALPHA"));
        backlog = state(alpha, "Backlog", 0);
        todo = state(alpha, "To Do", 1);
        todo.setInitialState(true);
        WorkflowState done = state(alpha, "Done", 2);
        done.setFinalState(true);
        workflowStateRepository.saveAll(List.of(backlog, todo, done));
        mario = userRepository.save(user("mario", Language.IT));
        projectMemberRepository.save(member(alpha, mario, ProjectRole.MEMBER));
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

    private RequestPostProcessor asCreator() {
        return jwtOf(CREATOR_IDENTITY_ID, TaskdulePermissions.PROJECT_MANAGE_ALL);
    }

    private MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, Object body) {
        return request.with(asCreator())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body));
    }
}
