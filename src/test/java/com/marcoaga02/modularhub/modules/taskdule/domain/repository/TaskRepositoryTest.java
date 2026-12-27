package com.marcoaga02.modularhub.modules.taskdule.domain.repository;

import com.marcoaga02.modularhub.config.BaseRepositoryTest;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.Project;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.Task;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.WorkflowState;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import java.util.List;

import static com.marcoaga02.modularhub.fixture.ProjectFixtures.project;
import static com.marcoaga02.modularhub.fixture.TaskFixtures.task;
import static com.marcoaga02.modularhub.fixture.WorkflowFixtures.state;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

class TaskRepositoryTest extends BaseRepositoryTest {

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
        beta = state(projectRepository.save(project("BETA")), "To Do", 0);
        workflowStateRepository.saveAll(List.of(todo, done, beta));
    }

    @Nested
    class FindLastRank {

        @Test
        void findLastRank_shouldReturnTheHighestRankOfTheProjectInByteOrder() {
            taskRepository.saveAll(List.of(task(todo, 1, "00z000"), task(done, 2, "00A000"), task(todo, 3, "00zz"),
                    task(beta, 1, "zzzzzz")));
            flushAndClear();

            assertThat(taskRepository.findLastRank(alpha)).hasValue("00zz");
        }

        @Test
        void findLastRank_shouldReturnEmpty_whenTheProjectHasNoTasks() {
            taskRepository.save(task(beta, 1, "001000"));
            flushAndClear();

            assertThat(taskRepository.findLastRank(alpha)).isEmpty();
        }
    }

    @Nested
    class FindByProjectOrderByRank {

        @Test
        void findByProjectOrderByRank_shouldReturnAllTheProjectTasksOrderedByRankInByteOrder() {
            taskRepository.saveAll(List.of(task(todo, 1, "00a000"), task(done, 2, "001000"), task(beta, 1, "000001"),
                    task(todo, 3, "00A000"), task(todo, 4, "001000i")));
            flushAndClear();

            assertThat(taskRepository.findByProjectOrderByRank(alpha)).extracting(Task::getNumber)
                    .containsExactly(2, 4, 3, 1);
        }

        @Test
        void findByProjectOrderByRank_shouldLoadTheProjectAndTheStateOfTheTasks() {
            taskRepository.save(task(done, 1, "001000"));
            flushAndClear();

            List<Task> tasks = taskRepository.findByProjectOrderByRank(alpha);
            entityManager.clear();

            assertThat(tasks).extracting(task -> task.getProject().getCode(), task -> task.getState().getName())
                    .containsExactly(tuple("ALPHA", "Done"));
        }
    }

    @Nested
    class FindAll {

        @Test
        void findAll_shouldLoadTheProjectAndTheStateOfTheTasks() {
            taskRepository.save(task(done, 1, "001000"));
            flushAndClear();

            List<Task> tasks = taskRepository.findAll(Specification.unrestricted(), Sort.by("rank"));
            entityManager.clear();

            assertThat(tasks).extracting(task -> task.getProject().getCode(), task -> task.getState().getName())
                    .containsExactly(tuple("ALPHA", "Done"));
        }
    }

    @Nested
    class ExistsByState {

        @Test
        void existsByState_shouldReturnTrue_whenATaskIsInTheState() {
            taskRepository.save(task(done, 1, "001000"));
            flushAndClear();

            assertThat(taskRepository.existsByState(done)).isTrue();
        }

        @Test
        void existsByState_shouldReturnFalse_whenNoTaskIsInTheState() {
            taskRepository.save(task(done, 1, "001000"));
            flushAndClear();

            assertThat(taskRepository.existsByState(todo)).isFalse();
        }
    }

    @Nested
    class CountByProject {

        @Test
        void countByProject_shouldCountOnlyTheTasksOfTheProject() {
            taskRepository.saveAll(List.of(task(todo, 1, "001000"), task(done, 2, "002000"), task(beta, 1, "001000")));
            flushAndClear();

            assertThat(taskRepository.countByProject(alpha)).isEqualTo(2);
        }
    }

    @Nested
    class CountByState {

        @Test
        void countByState_shouldCountOnlyTheTasksOfTheState() {
            taskRepository.saveAll(List.of(task(todo, 1, "001000"), task(done, 2, "002000"), task(todo, 3, "003000")));
            flushAndClear();

            assertThat(taskRepository.countByState(todo)).isEqualTo(2);
        }
    }

    @Nested
    class CountTasksByState {

        @Test
        void countTasksByState_shouldCountTheTasksOfEveryStateOfTheProjectThatHasTasks() {
            taskRepository.saveAll(List.of(task(todo, 1, "001000"), task(todo, 2, "002000"), task(beta, 1, "001000")));
            flushAndClear();

            assertThat(taskRepository.countTasksByState(alpha))
                    .containsExactly(new StateTaskCount(todo.getUuid(), 2));
        }
    }

    @Nested
    class MoveToState {

        @Test
        void moveToState_shouldMoveOnlyTheTasksOfTheSourceStateKeepingTheirRank() {
            taskRepository.saveAll(List.of(task(todo, 1, "001000"), task(done, 2, "002000"), task(todo, 3, "003000")));
            flushAndClear();

            taskRepository.moveToState(todo, done);
            flushAndClear();

            assertThat(taskRepository.findByProjectOrderByRank(alpha))
                    .extracting(Task::getNumber, task -> task.getState().getName(), Task::getRank)
                    .containsExactly(tuple(1, "Done", "001000"), tuple(2, "Done", "002000"), tuple(3, "Done", "003000"));
        }
    }

    @Nested
    class Constraints {

        @Test
        void save_shouldFail_whenTheNumberIsAlreadyUsedInTheProject() {
            taskRepository.save(task(todo, 1, "001000"));

            assertThatThrownBy(() -> taskRepository.saveAndFlush(task(done, 1, "002000")))
                    .isInstanceOf(DataIntegrityViolationException.class);
        }

        @Test
        void save_shouldAllowTheSameNumberInAnotherProject() {
            taskRepository.save(task(todo, 1, "001000"));
            taskRepository.saveAndFlush(task(beta, 1, "001000"));

            assertThat(taskRepository.count()).isEqualTo(2);
        }
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }
}
