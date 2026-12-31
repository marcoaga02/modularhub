package com.marcoaga02.modularhub.modules.taskdule.domain.repository.specification;

import com.marcoaga02.modularhub.config.BaseRepositoryTest;
import com.marcoaga02.modularhub.core.domain.model.Language;
import com.marcoaga02.modularhub.core.domain.model.User;
import com.marcoaga02.modularhub.core.domain.repository.UserRepository;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskCriteriaDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskPriorityDTO;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.Project;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.Task;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.TaskPriority;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.WorkflowState;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.ProjectRepository;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.TaskRepository;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.WorkflowStateRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;

import static com.marcoaga02.modularhub.fixture.ProjectFixtures.project;
import static com.marcoaga02.modularhub.fixture.TaskFixtures.assigned;
import static com.marcoaga02.modularhub.fixture.TaskFixtures.deleted;
import static com.marcoaga02.modularhub.fixture.TaskFixtures.task;
import static com.marcoaga02.modularhub.fixture.UserFixtures.user;
import static com.marcoaga02.modularhub.fixture.WorkflowFixtures.state;
import static org.assertj.core.api.Assertions.assertThat;

class TaskSpecificationTest extends BaseRepositoryTest {

    @Autowired
    private TaskRepository taskRepository;

    @Autowired
    private ProjectRepository projectRepository;

    @Autowired
    private WorkflowStateRepository workflowStateRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EntityManager entityManager;

    private Project alpha;

    private WorkflowState todo;

    private WorkflowState done;

    private WorkflowState beta;

    private User mario;

    private User luisa;

    @BeforeEach
    void setUp() {
        alpha = projectRepository.save(project("ALPHA"));
        todo = state(alpha, "To Do", 0);
        done = state(alpha, "Done", 1);
        WorkflowState blocked = state(alpha, "Blocked", 2);
        beta = state(projectRepository.save(project("BETA")), "To Do", 0);
        workflowStateRepository.saveAll(List.of(todo, done, blocked, beta));

        mario = userRepository.save(user("mario", Language.IT));
        luisa = userRepository.save(user("luisa", Language.IT));

        taskRepository.saveAll(List.of(
                assigned(task(todo, 1, "Login page", TaskPriority.HIGH), mario),
                assigned(task(done, 2, "Login API", TaskPriority.LOW), luisa),
                task(blocked, 3, "Footer", TaskPriority.HIGH),
                task(todo, 12, "Cookie banner", TaskPriority.MEDIUM),
                deleted(task(todo, 13, "Login deleted", TaskPriority.HIGH)),
                assigned(task(beta, 1, "Login page", TaskPriority.HIGH), mario)));
        entityManager.flush();
        entityManager.clear();
    }

    @Test
    void byCriteria_shouldReturnAllTheTasksOfTheProjectThatAreNotDeleted_whenThereAreNoFilters() {
        assertThat(find(new TaskCriteriaDTO())).containsExactlyInAnyOrder(1, 2, 3, 12);
    }

    @Test
    void byCriteria_shouldIgnoreTheListFilters_whenTheyAreEmpty() {
        assertThat(find(new TaskCriteriaDTO(List.of(), List.of(), null, List.of(), false)))
                .containsExactlyInAnyOrder(1, 2, 3, 12);
    }

    @Test
    void byCriteria_shouldReturnTheTasksInAnyOfTheStates() {
        assertThat(find(new TaskCriteriaDTO(List.of(todo.getUuid(), done.getUuid()), null, null, null, null)))
                .containsExactlyInAnyOrder(1, 2, 12);
    }

    @Test
    void byCriteria_shouldReturnEmpty_whenTheStateBelongsToAnotherProject() {
        assertThat(find(new TaskCriteriaDTO(List.of(beta.getUuid()), null, null, null, null))).isEmpty();
    }

    @Test
    void byCriteria_shouldReturnTheTasksWithAnyOfThePriorities() {
        assertThat(find(new TaskCriteriaDTO(null, List.of(TaskPriorityDTO.LOW, TaskPriorityDTO.MEDIUM), null, null,
                null)))
                .containsExactlyInAnyOrder(2, 12);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "  "})
    void byCriteria_shouldNotFilterByText_whenTextIsMissingOrBlank(String text) {
        assertThat(find(new TaskCriteriaDTO(null, null, text, null, null))).containsExactlyInAnyOrder(1, 2, 3, 12);
    }

    @Test
    void byCriteria_shouldMatchTheNameIgnoringCaseAndSurroundingSpaces() {
        assertThat(find(new TaskCriteriaDTO(null, null, " LOGIN\t", null, null))).containsExactlyInAnyOrder(1, 2);
    }

    @ParameterizedTest
    @ValueSource(strings = {"_", "%", "login_page"})
    void byCriteria_shouldMatchTheWildcardsLiterally(String text) {
        assertThat(find(new TaskCriteriaDTO(null, null, text, null, null))).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"ALPHA-12", "alpha-12", "a-12", "12"})
    void byCriteria_shouldMatchTheKeyIgnoringCase(String text) {
        assertThat(find(new TaskCriteriaDTO(null, null, text, null, null))).containsExactly(12);
    }

    @Test
    void byCriteria_shouldReturnTheTasksAssignedToAnyOfTheUsers() {
        assertThat(find(new TaskCriteriaDTO(null, null, null, List.of(mario.getUuid(), luisa.getUuid()), null)))
                .containsExactlyInAnyOrder(1, 2);
    }

    @Test
    void byCriteria_shouldReturnTheTasksWithoutAnAssignee_whenUnassignedIsTrue() {
        assertThat(find(new TaskCriteriaDTO(null, null, null, null, true))).containsExactlyInAnyOrder(3, 12);
    }

    @Test
    void byCriteria_shouldAddTheTasksWithoutAnAssigneeToThoseOfTheUsers_whenBothFiltersAreGiven() {
        assertThat(find(new TaskCriteriaDTO(null, null, null, List.of(mario.getUuid()), true)))
                .containsExactlyInAnyOrder(1, 3, 12);
    }

    @Test
    void byCriteria_shouldReturnOnlyTheTasksThatMatchAllTheFilters() {
        assertThat(find(new TaskCriteriaDTO(List.of(todo.getUuid(), done.getUuid()), List.of(TaskPriorityDTO.HIGH),
                "login", List.of(mario.getUuid()), true))).containsExactly(1);
    }

    private List<Integer> find(TaskCriteriaDTO criteria) {
        return taskRepository.findAll(TaskSpecification.byCriteria(alpha, criteria)).stream()
                .map(Task::getNumber)
                .toList();
    }
}
