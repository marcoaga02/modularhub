package com.marcoaga02.modularhub.modules.taskdule.domain.repository.specification;

import com.marcoaga02.modularhub.config.BaseRepositoryTest;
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
import static com.marcoaga02.modularhub.fixture.TaskFixtures.task;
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
    private EntityManager entityManager;

    private Project alpha;

    private WorkflowState todo;

    private WorkflowState done;

    private WorkflowState beta;

    @BeforeEach
    void setUp() {
        alpha = projectRepository.save(project("ALPHA"));
        todo = state(alpha, "To Do", 0);
        done = state(alpha, "Done", 1);
        WorkflowState blocked = state(alpha, "Blocked", 2);
        beta = state(projectRepository.save(project("BETA")), "To Do", 0);
        workflowStateRepository.saveAll(List.of(todo, done, blocked, beta));

        taskRepository.saveAll(List.of(
                task(todo, 1, "Login page", TaskPriority.HIGH),
                task(done, 2, "Login API", TaskPriority.LOW),
                task(blocked, 3, "Footer", TaskPriority.HIGH),
                task(todo, 12, "Cookie banner", TaskPriority.MEDIUM),
                task(beta, 1, "Login page", TaskPriority.HIGH)));
        entityManager.flush();
        entityManager.clear();
    }

    @Test
    void byCriteria_shouldReturnAllTheTasksOfTheProject_whenThereAreNoFilters() {
        assertThat(find(new TaskCriteriaDTO())).containsExactlyInAnyOrder(1, 2, 3, 12);
    }

    @Test
    void byCriteria_shouldIgnoreTheListFilters_whenTheyAreEmpty() {
        assertThat(find(new TaskCriteriaDTO(List.of(), List.of(), null))).containsExactlyInAnyOrder(1, 2, 3, 12);
    }

    @Test
    void byCriteria_shouldReturnTheTasksInAnyOfTheStates() {
        assertThat(find(new TaskCriteriaDTO(List.of(todo.getUuid(), done.getUuid()), null, null)))
                .containsExactlyInAnyOrder(1, 2, 12);
    }

    @Test
    void byCriteria_shouldReturnEmpty_whenTheStateBelongsToAnotherProject() {
        assertThat(find(new TaskCriteriaDTO(List.of(beta.getUuid()), null, null))).isEmpty();
    }

    @Test
    void byCriteria_shouldReturnTheTasksWithAnyOfThePriorities() {
        assertThat(find(new TaskCriteriaDTO(null, List.of(TaskPriorityDTO.LOW, TaskPriorityDTO.MEDIUM), null)))
                .containsExactlyInAnyOrder(2, 12);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "  "})
    void byCriteria_shouldNotFilterByText_whenTextIsMissingOrBlank(String text) {
        assertThat(find(new TaskCriteriaDTO(null, null, text))).containsExactlyInAnyOrder(1, 2, 3, 12);
    }

    @Test
    void byCriteria_shouldMatchTheNameIgnoringCaseAndSurroundingSpaces() {
        assertThat(find(new TaskCriteriaDTO(null, null, " LOGIN\t"))).containsExactlyInAnyOrder(1, 2);
    }

    @ParameterizedTest
    @ValueSource(strings = {"ALPHA-12", "alpha-12", "a-12", "12"})
    void byCriteria_shouldMatchTheKeyIgnoringCase(String text) {
        assertThat(find(new TaskCriteriaDTO(null, null, text))).containsExactly(12);
    }

    @Test
    void byCriteria_shouldReturnOnlyTheTasksThatMatchAllTheFilters() {
        assertThat(find(new TaskCriteriaDTO(List.of(todo.getUuid(), done.getUuid()), List.of(TaskPriorityDTO.HIGH),
                "login"))).containsExactly(1);
    }

    private List<Integer> find(TaskCriteriaDTO criteria) {
        return taskRepository.findAll(TaskSpecification.byCriteria(alpha, criteria)).stream()
                .map(Task::getNumber)
                .toList();
    }
}
