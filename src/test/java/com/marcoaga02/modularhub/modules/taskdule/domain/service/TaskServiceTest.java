package com.marcoaga02.modularhub.modules.taskdule.domain.service;

import com.marcoaga02.modularhub.core.domain.model.Language;
import com.marcoaga02.modularhub.core.domain.model.User;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskCreateRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskCriteriaDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskListResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.TaskduleExceptionCodes;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.project.ProjectNotFoundException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.task.TaskAssigneeNotMemberException;
import com.marcoaga02.modularhub.modules.taskdule.api.mapper.TaskMapper;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.Project;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.ProjectRole;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.Task;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.WorkflowState;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.ProjectMemberRepository;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.TaskRepository;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.WorkflowStateRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import java.util.List;
import java.util.Optional;

import static com.marcoaga02.modularhub.fixture.ProjectFixtures.member;
import static com.marcoaga02.modularhub.fixture.ProjectFixtures.project;
import static com.marcoaga02.modularhub.fixture.TaskFixtures.task;
import static com.marcoaga02.modularhub.fixture.UserFixtures.user;
import static com.marcoaga02.modularhub.fixture.WorkflowFixtures.state;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TaskServiceTest {

    private static final String PROJECT_UUID = "project-uuid";
    private static final TaskResponseDTO RESPONSE = new TaskResponseDTO();
    private static final Sort BY_RANK = Sort.by("rank");

    @Mock
    private TaskRepository taskRepository;

    @Mock
    private ProjectAccessService projectAccessService;

    @Mock
    private WorkflowStateRepository workflowStateRepository;

    @Mock
    private ProjectMemberRepository projectMemberRepository;

    @Mock
    private TaskMapper taskMapper;

    @InjectMocks
    private TaskService taskService;

    private Project project;

    private WorkflowState todo;

    @BeforeEach
    void setUp() {
        project = project("ALPHA");
        todo = state(project, "To Do", 0);
        todo.setInitialState(true);
    }

    @Nested
    class GetTasks {

        @Test
        void getTasks_shouldReturnTheTasksFoundOrderedByRankAndTheTotalOfTheProject() {
            Task first = task(todo, 2, "001000");
            Task second = task(todo, 1, "002000");
            TaskResponseDTO secondResponse = new TaskResponseDTO();
            when(projectAccessService.getVisibleProject(PROJECT_UUID)).thenReturn(project);
            when(taskRepository.findAll(ArgumentMatchers.<Specification<Task>>any(), eq(BY_RANK))).thenReturn(List.of(first, second));
            when(taskRepository.countByProject(project)).thenReturn(12L);
            when(taskMapper.toDto(first)).thenReturn(RESPONSE);
            when(taskMapper.toDto(second)).thenReturn(secondResponse);

            assertThat(taskService.getTasks(PROJECT_UUID, new TaskCriteriaDTO()))
                    .extracting(TaskListResponseDTO::getTotal, TaskListResponseDTO::getTasks)
                    .containsExactly(12L, List.of(RESPONSE, secondResponse));
            verify(taskRepository).countByProject(project);
            verify(taskRepository).findAll(ArgumentMatchers.<Specification<Task>>any(), eq(BY_RANK));
        }

        @Test
        void getTasks_shouldThrowProjectNotFoundException_whenTheProjectIsNotVisible() {
            when(projectAccessService.getVisibleProject(PROJECT_UUID)).thenThrow(new ProjectNotFoundException(PROJECT_UUID));

            assertThatThrownBy(() -> taskService.getTasks(PROJECT_UUID, new TaskCriteriaDTO()))
                    .isInstanceOfSatisfying(ProjectNotFoundException.class, ex -> assertThat(ex.getErrorCode())
                            .isEqualTo(TaskduleExceptionCodes.Model.Project.NOT_FOUND));
            verifyNoInteractions(taskRepository, taskMapper);
        }
    }

    @Nested
    class CreateTask {

        @Test
        void createTask_shouldSaveTheTaskWithTheNextNumberInTheInitialStateAfterTheLastRank() {
            project.setLastTaskNumber(4);
            TaskCreateRequestDTO request = request(" Login page ");
            givenProjectWithInitialState();
            when(taskMapper.toEntity(request)).thenReturn(new Task());
            when(taskRepository.findLastRank(project)).thenReturn(Optional.of("004000"));
            when(taskRepository.save(any())).then(returnsFirstArg());
            when(taskMapper.toDto(any())).thenReturn(RESPONSE);

            TaskResponseDTO result = taskService.createTask(PROJECT_UUID, request);

            assertThat(result).isSameAs(RESPONSE);
            assertThat(request.getName()).isEqualTo("Login page");
            assertThat(project.getLastTaskNumber()).isEqualTo(5);
            Task saved = saved();
            assertThat(saved)
                    .extracting(Task::getProject, Task::getNumber, Task::getState, Task::getRank)
                    .containsExactly(project, 5, todo, "005000");
            verify(taskMapper).toDto(saved);
            verify(taskRepository, never()).findByProjectOrderByRank(any());
        }

        @Test
        void createTask_shouldLeaveTheTaskUnassigned_whenTheAssigneeIsMissing() {
            TaskCreateRequestDTO request = request("Login page");
            givenProjectWithInitialState();
            when(taskMapper.toEntity(request)).thenReturn(new Task());
            when(taskRepository.save(any())).then(returnsFirstArg());

            taskService.createTask(PROJECT_UUID, request);

            assertThat(saved().getAssignee()).isNull();
            verifyNoInteractions(projectMemberRepository);
        }

        @Test
        void createTask_shouldAssignTheTask_whenTheAssigneeIsAMemberOfTheProject() {
            User mario = user("mario", Language.IT);
            TaskCreateRequestDTO request = request("Login page").assigneeId(mario.getUuid());
            givenProjectWithInitialState();
            when(taskMapper.toEntity(request)).thenReturn(new Task());
            when(projectMemberRepository.findByProjectAndUser_Uuid(project, mario.getUuid()))
                    .thenReturn(Optional.of(member(project, mario, ProjectRole.MEMBER)));
            when(taskRepository.save(any())).then(returnsFirstArg());

            taskService.createTask(PROJECT_UUID, request);

            assertThat(saved().getAssignee()).isSameAs(mario);
        }

        @Test
        void createTask_shouldThrowBadRequestAndSaveNothing_whenTheAssigneeIsNotAMemberOfTheProject() {
            TaskCreateRequestDTO request = request("Login page").assigneeId("user-uuid");
            givenProjectWithInitialState();
            when(taskMapper.toEntity(request)).thenReturn(new Task());
            when(projectMemberRepository.findByProjectAndUser_Uuid(project, "user-uuid")).thenReturn(Optional.empty());

            assertThatThrownBy(() -> taskService.createTask(PROJECT_UUID, request))
                    .isInstanceOfSatisfying(TaskAssigneeNotMemberException.class, ex -> assertThat(ex.getErrorCode())
                            .isEqualTo(TaskduleExceptionCodes.Model.Task.ASSIGNEE_NOT_MEMBER));
            verify(taskRepository, never()).save(any());
        }

        @Test
        void createTask_shouldUseTheInitialRankAndNumberOne_whenTheProjectHasNoTasks() {
            TaskCreateRequestDTO request = request("Login page");
            givenProjectWithInitialState();
            when(taskMapper.toEntity(request)).thenReturn(new Task());
            when(taskRepository.findLastRank(project)).thenReturn(Optional.empty());
            when(taskRepository.save(any())).then(returnsFirstArg());

            taskService.createTask(PROJECT_UUID, request);

            assertThat(saved()).extracting(Task::getNumber, Task::getRank).containsExactly(1, "001000");
        }

        @Test
        void createTask_shouldRebalanceTheRanksOfTheProject_whenTheNextRankIsTooLong() {
            TaskCreateRequestDTO request = request("Login page");
            Task first = task(todo, 1, "zzzzzzzzzzzy");
            Task second = task(todo, 2, "zzzzzzzzzzzz");
            givenProjectWithInitialState();
            when(taskMapper.toEntity(request)).thenReturn(new Task());
            when(taskRepository.findLastRank(project)).thenReturn(Optional.of(second.getRank()));
            when(taskRepository.findByProjectOrderByRank(project)).thenReturn(List.of(first, second));
            when(taskRepository.save(any())).then(returnsFirstArg());

            taskService.createTask(PROJECT_UUID, request);

            assertThat(List.of(first.getRank(), second.getRank(), saved().getRank()))
                    .containsExactly("001000", "002000", "003000");
        }

        @Test
        void createTask_shouldThrowProjectNotFoundException_whenTheProjectIsNotVisible() {
            TaskCreateRequestDTO request = request("Login page");
            when(projectAccessService.getVisibleProjectWithLock(PROJECT_UUID))
                    .thenThrow(new ProjectNotFoundException(PROJECT_UUID));

            assertThatThrownBy(() -> taskService.createTask(PROJECT_UUID, request))
                    .isInstanceOfSatisfying(ProjectNotFoundException.class, ex -> assertThat(ex.getErrorCode())
                            .isEqualTo(TaskduleExceptionCodes.Model.Project.NOT_FOUND));
            verifyNoInteractions(taskRepository, taskMapper);
        }
    }

    private void givenProjectWithInitialState() {
        when(projectAccessService.getVisibleProjectWithLock(PROJECT_UUID)).thenReturn(project);
        when(workflowStateRepository.findByProjectAndInitialStateTrue(project)).thenReturn(Optional.of(todo));
    }

    private Task saved() {
        ArgumentCaptor<Task> saved = ArgumentCaptor.forClass(Task.class);
        verify(taskRepository).save(saved.capture());
        return saved.getValue();
    }

    private static TaskCreateRequestDTO request(String name) {
        return new TaskCreateRequestDTO().name(name);
    }
}
