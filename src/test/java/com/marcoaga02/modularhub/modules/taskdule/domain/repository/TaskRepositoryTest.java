package com.marcoaga02.modularhub.modules.taskdule.domain.repository;

import com.marcoaga02.modularhub.config.BaseRepositoryTest;
import com.marcoaga02.modularhub.core.domain.model.Language;
import com.marcoaga02.modularhub.core.domain.model.User;
import com.marcoaga02.modularhub.core.domain.repository.UserRepository;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.Project;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.Task;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.WorkflowState;
import jakarta.persistence.EntityManager;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import java.util.List;

import static com.marcoaga02.modularhub.fixture.ProjectFixtures.project;
import static com.marcoaga02.modularhub.fixture.TaskFixtures.assigned;
import static com.marcoaga02.modularhub.fixture.TaskFixtures.deleted;
import static com.marcoaga02.modularhub.fixture.TaskFixtures.task;
import static com.marcoaga02.modularhub.fixture.UserFixtures.user;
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
        beta = state(projectRepository.save(project("BETA")), "To Do", 0);
        workflowStateRepository.saveAll(List.of(todo, done, beta));
        mario = userRepository.save(user("mario", Language.IT));
        luisa = userRepository.save(user("luisa", Language.IT));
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
    class FindFirstRank {

        @Test
        void findFirstRank_shouldReturnTheLowestRankOfTheProjectIncludingTheDeletedTasks() {
            taskRepository.saveAll(List.of(task(todo, 1, "003000"), deleted(task(done, 2, "002000")),
                    task(beta, 1, "001000")));
            flushAndClear();

            assertThat(taskRepository.findFirstRank(alpha)).hasValue("002000");
        }
    }

    @Nested
    class FindNextRank {

        @Test
        void findNextRank_shouldReturnTheClosestHigherRankOfTheProjectIncludingTheDeletedTasks() {
            taskRepository.saveAll(List.of(task(todo, 1, "001000"), deleted(task(done, 2, "001000i")),
                    task(todo, 3, "002000"), task(beta, 1, "0010001")));
            flushAndClear();

            assertThat(taskRepository.findNextRank(alpha, "001000")).hasValue("001000i");
        }

        @Test
        void findNextRank_shouldReturnEmpty_whenTheRankIsTheLast() {
            taskRepository.saveAll(List.of(task(todo, 1, "001000"), task(beta, 1, "002000")));
            flushAndClear();

            assertThat(taskRepository.findNextRank(alpha, "001000")).isEmpty();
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

        @Test
        void findAll_shouldLoadTheAssigneesWithASingleQuery() {
            taskRepository.saveAll(List.of(assigned(task(todo, 1, "001000"), mario),
                    assigned(task(todo, 2, "002000"), luisa), task(todo, 3, "003000")));
            flushAndClear();
            Statistics statistics = entityManager.getEntityManagerFactory().unwrap(SessionFactory.class)
                    .getStatistics();
            statistics.setStatisticsEnabled(true);
            statistics.clear();

            List<Task> tasks = taskRepository.findAll(Specification.unrestricted(), Sort.by("rank"));

            assertThat(tasks).extracting(Task::getAssignee).containsExactly(mario, luisa, null);
            assertThat(statistics.getPrepareStatementCount()).isEqualTo(1);
        }
    }

    @Nested
    class FindByProjectAndUuidAndDeletedOnIsNull {

        @Test
        void findByProjectAndUuidAndDeletedOnIsNull_shouldReturnTheTaskOfTheProject() {
            Task task = taskRepository.save(task(todo, 1, "001000"));
            flushAndClear();

            assertThat(taskRepository.findByProjectAndUuidAndDeletedOnIsNull(alpha, task.getUuid())).hasValue(task);
        }

        @Test
        void findByProjectAndUuidAndDeletedOnIsNull_shouldReturnEmpty_whenTheTaskBelongsToAnotherProject() {
            Task task = taskRepository.save(task(beta, 1, "001000"));
            flushAndClear();

            assertThat(taskRepository.findByProjectAndUuidAndDeletedOnIsNull(alpha, task.getUuid())).isEmpty();
        }

        @Test
        void findByProjectAndUuidAndDeletedOnIsNull_shouldReturnEmpty_whenTheTaskIsDeleted() {
            Task task = taskRepository.save(deleted(task(todo, 1, "001000")));
            flushAndClear();

            assertThat(taskRepository.findByProjectAndUuidAndDeletedOnIsNull(alpha, task.getUuid())).isEmpty();
        }
    }

    @Nested
    class ExistsByStateAndDeletedOnIsNull {

        @Test
        void existsByStateAndDeletedOnIsNull_shouldReturnTrue_whenATaskIsInTheState() {
            taskRepository.save(task(done, 1, "001000"));
            flushAndClear();

            assertThat(taskRepository.existsByStateAndDeletedOnIsNull(done)).isTrue();
        }

        @Test
        void existsByStateAndDeletedOnIsNull_shouldReturnFalse_whenTheStateHasOnlyDeletedTasks() {
            taskRepository.saveAll(List.of(task(done, 1, "001000"), deleted(task(todo, 2, "002000"))));
            flushAndClear();

            assertThat(taskRepository.existsByStateAndDeletedOnIsNull(todo)).isFalse();
        }
    }

    @Nested
    class CountByProjectAndDeletedOnIsNull {

        @Test
        void countByProjectAndDeletedOnIsNull_shouldCountOnlyTheTasksOfTheProjectThatAreNotDeleted() {
            taskRepository.saveAll(List.of(task(todo, 1, "001000"), task(done, 2, "002000"),
                    deleted(task(todo, 3, "003000")), task(beta, 1, "001000")));
            flushAndClear();

            assertThat(taskRepository.countByProjectAndDeletedOnIsNull(alpha)).isEqualTo(2);
        }
    }

    @Nested
    class CountByStateAndDeletedOnIsNull {

        @Test
        void countByStateAndDeletedOnIsNull_shouldCountOnlyTheTasksOfTheStateThatAreNotDeleted() {
            taskRepository.saveAll(List.of(task(todo, 1, "001000"), task(done, 2, "002000"), task(todo, 3, "003000"),
                    deleted(task(todo, 4, "004000"))));
            flushAndClear();

            assertThat(taskRepository.countByStateAndDeletedOnIsNull(todo)).isEqualTo(2);
        }
    }

    @Nested
    class CountTasksByState {

        @Test
        void countTasksByState_shouldCountTheTasksThatAreNotDeletedOfEveryStateOfTheProject() {
            taskRepository.saveAll(List.of(task(todo, 1, "001000"), task(todo, 2, "002000"),
                    deleted(task(todo, 3, "003000")), deleted(task(done, 4, "004000")), task(beta, 1, "001000")));
            flushAndClear();

            assertThat(taskRepository.countTasksByState(alpha))
                    .containsExactly(new StateTaskCount(todo.getUuid(), 2));
        }
    }

    @Nested
    class UpdateRank {

        @Test
        void updateRank_shouldChangeOnlyTheRankOfTheTask() {
            Task moved = task(todo, 1, "001000");
            taskRepository.saveAll(List.of(moved, task(todo, 2, "002000")));
            flushAndClear();

            taskRepository.updateRank(moved, "003000");
            flushAndClear();

            assertThat(taskRepository.findByProjectOrderByRank(alpha))
                    .extracting(Task::getNumber, Task::getRank)
                    .containsExactly(tuple(2, "002000"), tuple(1, "003000"));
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
    class Unassign {

        @Test
        void unassign_shouldClearTheAssigneeOnlyOfTheTasksOfTheUserInTheProject() {
            Task ofMario = assigned(task(todo, 1, "001000"), mario);
            Task ofLuisa = assigned(task(todo, 2, "002000"), luisa);
            Task inBeta = assigned(task(beta, 1, "001000"), mario);
            taskRepository.saveAll(List.of(ofMario, ofLuisa, inBeta));

            taskRepository.unassign(alpha, mario);
            entityManager.clear();

            assertThat(taskRepository.findAll()).extracting(Task::getUuid, Task::getAssignee)
                    .containsExactlyInAnyOrder(tuple(ofMario.getUuid(), null), tuple(ofLuisa.getUuid(), luisa),
                            tuple(inBeta.getUuid(), mario));
        }
    }

    @Nested
    class UnassignFromAllProjects {

        @Test
        void unassignFromAllProjects_shouldClearTheAssigneeOnlyOfTheTasksOfTheUser() {
            Task ofMario = assigned(task(todo, 1, "001000"), mario);
            Task ofLuisa = assigned(task(todo, 2, "002000"), luisa);
            Task inBeta = assigned(task(beta, 1, "001000"), mario);
            taskRepository.saveAll(List.of(ofMario, ofLuisa, inBeta));

            taskRepository.unassignFromAllProjects(mario);
            entityManager.clear();

            assertThat(taskRepository.findAll()).extracting(Task::getUuid, Task::getAssignee)
                    .containsExactlyInAnyOrder(tuple(ofMario.getUuid(), null), tuple(ofLuisa.getUuid(), luisa),
                            tuple(inBeta.getUuid(), null));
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
