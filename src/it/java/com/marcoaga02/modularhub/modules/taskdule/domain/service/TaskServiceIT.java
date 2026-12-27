package com.marcoaga02.modularhub.modules.taskdule.domain.service;

import com.marcoaga02.modularhub.config.BaseITWithMockIdentity;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskCreateRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.Project;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.Task;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.WorkflowState;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.ProjectRepository;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.TaskRepository;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.WorkflowStateRepository;
import com.marcoaga02.modularhub.modules.taskdule.util.constant.TaskdulePermissions;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.IntStream;

import static com.marcoaga02.modularhub.fixture.ProjectFixtures.project;
import static com.marcoaga02.modularhub.fixture.SecurityFixtures.authenticate;
import static com.marcoaga02.modularhub.fixture.TaskFixtures.task;
import static com.marcoaga02.modularhub.fixture.WorkflowFixtures.state;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

class TaskServiceIT extends BaseITWithMockIdentity {

    private static final int CONCURRENT_TASKS = 10;

    @Autowired
    private TaskService taskService;

    @Autowired
    private ProjectRepository projectRepository;

    @Autowired
    private WorkflowStateRepository workflowStateRepository;

    @Autowired
    private TaskRepository taskRepository;

    private Project alpha;

    private WorkflowState todo;

    @BeforeEach
    void setUp() {
        alpha = projectRepository.save(project("ALPHA"));
        todo = state(alpha, "To Do", 0);
        todo.setInitialState(true);
        workflowStateRepository.save(todo);
    }

    @AfterEach
    void cleanUp() {
        taskRepository.deleteAll();
        workflowStateRepository.deleteAll();
        projectRepository.deleteAll();
    }

    @Test
    void createTask_shouldGiveDistinctNumbersAndRanks_whenTasksAreCreatedConcurrently() throws Exception {
        List<Callable<String>> creations = IntStream.rangeClosed(1, CONCURRENT_TASKS)
                .<Callable<String>>mapToObj(index -> () -> createTask("Task " + index).getKey())
                .toList();

        List<String> keys;
        try (ExecutorService executor = Executors.newFixedThreadPool(CONCURRENT_TASKS)) {
            List<Future<String>> results = executor.invokeAll(creations);
            keys = results.stream().map(this::getResult).toList();
        }

        assertThat(keys).containsExactlyInAnyOrderElementsOf(
                IntStream.rangeClosed(1, CONCURRENT_TASKS).mapToObj(number -> "ALPHA-" + number).toList());
        List<Task> tasks = taskRepository.findByProjectOrderByRank(alpha);
        assertThat(tasks).extracting(Task::getNumber)
                .containsExactlyElementsOf(IntStream.rangeClosed(1, CONCURRENT_TASKS).boxed().toList());
        assertThat(tasks).extracting(Task::getRank).doesNotHaveDuplicates();
        assertThat(projectRepository.findByUuidAndDeletedOnIsNull(alpha.getUuid()).orElseThrow().getLastTaskNumber())
                .isEqualTo(CONCURRENT_TASKS);
    }

    @Test
    void createTask_shouldRebalanceTheStoredRanksKeepingTheOrder_whenTheNextRankIsTooLong() {
        taskRepository.saveAll(List.of(task(todo, 1, "zzzzzzzzzzzx"), task(todo, 2, "zzzzzzzzzzzy"),
                task(todo, 3, "zzzzzzzzzzzz")));
        alpha.setLastTaskNumber(3);
        projectRepository.save(alpha);

        createTask("Task 4");

        assertThat(taskRepository.findByProjectOrderByRank(alpha))
                .extracting(Task::getNumber, Task::getRank)
                .containsExactly(
                        tuple(1, "001000"),
                        tuple(2, "002000"),
                        tuple(3, "003000"),
                        tuple(4, "004000"));
    }

    private TaskResponseDTO createTask(String name) {
        authenticate("creator-identity-id", TaskdulePermissions.PROJECT_MANAGE_ALL);
        try {
            return taskService.createTask(alpha.getUuid(), new TaskCreateRequestDTO().name(name));
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    private String getResult(Future<String> result) {
        try {
            return result.get();
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }
}
