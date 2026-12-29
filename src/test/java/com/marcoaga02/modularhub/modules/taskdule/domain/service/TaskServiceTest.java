package com.marcoaga02.modularhub.modules.taskdule.domain.service;

import com.marcoaga02.modularhub.core.api.exception.ApplicationException;
import com.marcoaga02.modularhub.core.domain.model.Language;
import com.marcoaga02.modularhub.core.domain.model.User;
import com.marcoaga02.modularhub.core.domain.repository.UserRepository;
import com.marcoaga02.modularhub.core.domain.service.AccountService;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskAssigneeUpdateRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskCreateRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskCriteriaDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskDescriptionUpdateRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskDetailResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskListResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskNameUpdateRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskPositionUpdateRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskPriorityDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskPriorityUpdateRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskStateUpdateRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.TaskduleExceptionCodes;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.project.ProjectNotFoundException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.task.TaskAssigneeNotMemberException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.task.TaskDeletionForbiddenException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.task.TaskNotFoundException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.task.TaskTransitionNotAllowedException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.workflow.WorkflowStateNotFoundException;
import com.marcoaga02.modularhub.modules.taskdule.api.mapper.TaskMapper;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.Project;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.ProjectRole;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.Task;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.TaskPriority;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.WorkflowState;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.ProjectMemberRepository;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.TaskRepository;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.WorkflowStateRepository;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.mockito.InOrder;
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
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TaskServiceTest {

    private static final String PROJECT_UUID = "project-uuid";
    private static final String TASK_UUID = "task-uuid";
    private static final String AUTHOR_ID = "identity-author";
    private static final String EDITOR_ID = "identity-editor";
    private static final TaskDetailResponseDTO DETAIL = new TaskDetailResponseDTO();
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
    private UserRepository userRepository;

    @Mock
    private AccountService accountService;

    @Mock
    private TaskMapper taskMapper;

    @InjectMocks
    private TaskService taskService;

    private Project project;

    private WorkflowState todo;

    private Task task;

    @BeforeEach
    void setUp() {
        project = project("ALPHA");
        todo = state(project, "To Do", 0);
        todo.setInitialState(true);
        task = task(todo, 1, "001000");
        task.setCreatedBy(AUTHOR_ID);
        task.setUpdatedBy(EDITOR_ID);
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
            when(taskRepository.countByProjectAndDeletedOnIsNull(project)).thenReturn(12L);
            when(taskMapper.toDto(first)).thenReturn(RESPONSE);
            when(taskMapper.toDto(second)).thenReturn(secondResponse);

            assertThat(taskService.getTasks(PROJECT_UUID, new TaskCriteriaDTO()))
                    .extracting(TaskListResponseDTO::getTotal, TaskListResponseDTO::getTasks)
                    .containsExactly(12L, List.of(RESPONSE, secondResponse));
            verify(taskRepository).countByProjectAndDeletedOnIsNull(project);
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

        @ParameterizedTest
        @NullSource
        @ValueSource(strings = {"", " \n "})
        void createTask_shouldLeaveTheDescriptionNull_whenItIsMissingOrBlank(String description) {
            TaskCreateRequestDTO request = request("Login page").description(description);
            givenProjectWithInitialState();
            when(taskMapper.toEntity(request)).thenReturn(new Task());
            when(taskRepository.save(any())).then(returnsFirstArg());

            taskService.createTask(PROJECT_UUID, request);

            assertThat(request.getDescription()).isNull();
        }

        @Test
        void createTask_shouldAssignTheTask_whenTheAssigneeIsAMemberOfTheProject() {
            User mario = user("mario", Language.IT);
            TaskCreateRequestDTO request = request("Login page").assigneeId(mario.getUuid());
            givenProjectWithInitialState();
            when(taskMapper.toEntity(request)).thenReturn(new Task());
            when(projectMemberRepository.findByProjectAndUserUuid(project, mario.getUuid()))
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
            when(projectMemberRepository.findByProjectAndUserUuid(project, "user-uuid")).thenReturn(Optional.empty());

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

            verify(taskRepository).updateRank(first, "001000");
            verify(taskRepository).updateRank(second, "002000");
            assertThat(saved().getRank()).isEqualTo("003000");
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

    @Nested
    class GetTask {

        @Test
        void getTask_shouldReturnTheTaskWithItsAuthorAndEditor() {
            User author = user("author", Language.IT);
            User editor = user("editor", Language.IT);
            when(projectAccessService.getVisibleProject(PROJECT_UUID)).thenReturn(project);
            when(taskRepository.findByProjectAndUuidAndDeletedOnIsNull(project, TASK_UUID))
                    .thenReturn(Optional.of(task));
            when(userRepository.findByIdentityId(AUTHOR_ID)).thenReturn(Optional.of(author));
            when(userRepository.findByIdentityId(EDITOR_ID)).thenReturn(Optional.of(editor));
            when(taskMapper.toDetailDto(task, author, editor)).thenReturn(DETAIL);

            assertThat(taskService.getTask(PROJECT_UUID, TASK_UUID)).isSameAs(DETAIL);
            verify(taskMapper).toDetailDto(task, author, editor);
        }

        @Test
        void getTask_shouldLeaveTheAuthorAndTheEditorEmpty_whenTheyAreUnknown() {
            task.setUpdatedBy(null);
            when(projectAccessService.getVisibleProject(PROJECT_UUID)).thenReturn(project);
            when(taskRepository.findByProjectAndUuidAndDeletedOnIsNull(project, TASK_UUID))
                    .thenReturn(Optional.of(task));
            when(userRepository.findByIdentityId(AUTHOR_ID)).thenReturn(Optional.empty());
            when(taskMapper.toDetailDto(task, null, null)).thenReturn(DETAIL);

            assertThat(taskService.getTask(PROJECT_UUID, TASK_UUID)).isSameAs(DETAIL);
            verify(userRepository, never()).findByIdentityId(null);
        }

        @Test
        void getTask_shouldThrowTaskNotFoundException_whenTheTaskIsNotInTheProject() {
            when(projectAccessService.getVisibleProject(PROJECT_UUID)).thenReturn(project);
            when(taskRepository.findByProjectAndUuidAndDeletedOnIsNull(project, TASK_UUID))
                    .thenReturn(Optional.empty());

            assertError(() -> taskService.getTask(PROJECT_UUID, TASK_UUID), TaskNotFoundException.class,
                    TaskduleExceptionCodes.Model.Task.NOT_FOUND);
            verifyNoInteractions(taskMapper);
        }
    }

    @Nested
    class UpdateName {

        @Test
        void updateName_shouldSetTheNameWithoutSurroundingSpaces() {
            givenTaskForChange();
            givenDetail();

            assertThat(taskService.updateName(PROJECT_UUID, TASK_UUID, new TaskNameUpdateRequestDTO().name(" Login ")))
                    .isSameAs(DETAIL);
            assertThat(task.getName()).isEqualTo("Login");
            verifyFlushedBeforeMapping();
        }

        @Test
        void updateName_shouldThrowTaskNotFoundException_whenTheTaskIsNotInTheProject() {
            TaskNameUpdateRequestDTO request = new TaskNameUpdateRequestDTO().name("Login");
            when(projectAccessService.getVisibleProjectWithLock(PROJECT_UUID)).thenReturn(project);
            when(taskRepository.findByProjectAndUuidAndDeletedOnIsNull(project, TASK_UUID))
                    .thenReturn(Optional.empty());

            assertError(() -> taskService.updateName(PROJECT_UUID, TASK_UUID, request), TaskNotFoundException.class,
                    TaskduleExceptionCodes.Model.Task.NOT_FOUND);
            verifyNoInteractions(taskMapper);
        }
    }

    @Nested
    class UpdateDescription {

        @Test
        void updateDescription_shouldSetTheDescription() {
            givenTaskForChange();
            givenDetail();

            assertThat(updateDescription("Details")).isSameAs(DETAIL);
            assertThat(task.getDescription()).isEqualTo("Details");
            verifyFlushedBeforeMapping();
        }

        @ParameterizedTest
        @NullSource
        @ValueSource(strings = {"", " \n "})
        void updateDescription_shouldClearTheDescription_whenItIsMissingOrBlank(String description) {
            task.setDescription("Details");
            givenTaskForChange();

            updateDescription(description);

            assertThat(task.getDescription()).isNull();
        }

        private TaskDetailResponseDTO updateDescription(String description) {
            return taskService.updateDescription(PROJECT_UUID, TASK_UUID,
                    new TaskDescriptionUpdateRequestDTO().description(description));
        }
    }

    @Nested
    class UpdatePriority {

        @Test
        void updatePriority_shouldSetThePriority() {
            givenTaskForChange();
            givenDetail();
            when(taskMapper.toPriority(TaskPriorityDTO.HIGHEST)).thenReturn(TaskPriority.HIGHEST);

            assertThat(taskService.updatePriority(PROJECT_UUID, TASK_UUID,
                    new TaskPriorityUpdateRequestDTO().priority(TaskPriorityDTO.HIGHEST))).isSameAs(DETAIL);
            assertThat(task.getPriority()).isEqualTo(TaskPriority.HIGHEST);
            verifyFlushedBeforeMapping();
        }
    }

    @Nested
    class UpdateState {

        private WorkflowState done;

        @BeforeEach
        void setUp() {
            done = state(project, "Done", 1);
        }

        @Test
        void updateState_shouldMoveTheTask_whenTheTransitionIsAllowed() {
            todo.getTargets().add(done);
            givenTaskForChange();
            givenStates();
            givenDetail();

            assertThat(updateState(done.getUuid())).isSameAs(DETAIL);
            assertThat(task.getState()).isSameAs(done);
            verifyFlushedBeforeMapping();
        }

        @Test
        void updateState_shouldKeepTheState_whenItIsTheCurrentOne() {
            givenTaskForChange();
            givenStates();
            givenDetail();

            assertThat(updateState(todo.getUuid())).isSameAs(DETAIL);
            assertThat(task.getState()).isSameAs(todo);
        }

        @Test
        void updateState_shouldThrowConflictAndKeepTheState_whenTheTransitionIsNotAllowed() {
            done.getTargets().add(todo);
            givenTaskForChange();
            givenStates();

            assertError(() -> updateState(done.getUuid()), TaskTransitionNotAllowedException.class,
                    TaskduleExceptionCodes.Model.Task.TRANSITION_NOT_ALLOWED);
            assertThat(task.getState()).isSameAs(todo);
            verifyNoInteractions(taskMapper);
        }

        @Test
        void updateState_shouldThrowWorkflowStateNotFoundException_whenTheStateIsNotInTheProject() {
            givenTaskForChange();
            givenStates();

            assertError(() -> updateState("unknown-uuid"), WorkflowStateNotFoundException.class,
                    TaskduleExceptionCodes.Model.WorkflowState.NOT_FOUND);
            assertThat(task.getState()).isSameAs(todo);
        }

        private void givenStates() {
            when(workflowStateRepository.findByProjectOrderByPosition(project)).thenReturn(List.of(todo, done));
        }

        private TaskDetailResponseDTO updateState(String stateUuid) {
            return taskService.updateState(PROJECT_UUID, TASK_UUID, new TaskStateUpdateRequestDTO().stateId(stateUuid));
        }
    }

    @Nested
    class UpdateAssignee {

        private final User mario = user("mario", Language.IT);

        @Test
        void updateAssignee_shouldAssignTheTask_whenTheUserIsAMemberOfTheProject() {
            givenTaskForChange();
            givenDetail();
            when(projectMemberRepository.findByProjectAndUserUuid(project, mario.getUuid()))
                    .thenReturn(Optional.of(member(project, mario, ProjectRole.MEMBER)));

            assertThat(updateAssignee(mario.getUuid())).isSameAs(DETAIL);
            assertThat(task.getAssignee()).isSameAs(mario);
            verifyFlushedBeforeMapping();
        }

        @Test
        void updateAssignee_shouldUnassignTheTask_whenTheUserIsMissing() {
            task.setAssignee(mario);
            givenTaskForChange();

            updateAssignee(null);

            assertThat(task.getAssignee()).isNull();
            verifyNoInteractions(projectMemberRepository);
        }

        @Test
        void updateAssignee_shouldThrowBadRequestAndKeepTheAssignee_whenTheUserIsNotAMemberOfTheProject() {
            task.setAssignee(mario);
            givenTaskForChange();
            when(projectMemberRepository.findByProjectAndUserUuid(project, "user-uuid")).thenReturn(Optional.empty());

            assertError(() -> updateAssignee("user-uuid"), TaskAssigneeNotMemberException.class,
                    TaskduleExceptionCodes.Model.Task.ASSIGNEE_NOT_MEMBER);
            assertThat(task.getAssignee()).isSameAs(mario);
        }

        private TaskDetailResponseDTO updateAssignee(String userUuid) {
            return taskService.updateAssignee(PROJECT_UUID, TASK_UUID,
                    new TaskAssigneeUpdateRequestDTO().assigneeId(userUuid));
        }
    }

    @Nested
    class UpdatePosition {

        private Task previous;

        @BeforeEach
        void setUp() {
            previous = task(todo, 2, "002000");
        }

        @Test
        void updatePosition_shouldPutTheTaskBetweenThePreviousOneAndTheNext() {
            givenTaskForChange();
            givenPrevious();
            when(taskRepository.findNextRank(project, "002000")).thenReturn(Optional.of("004000"));

            updatePosition(previous.getUuid());

            verify(taskRepository).updateRank(task, "003000");
            verify(taskRepository, never()).findByProjectOrderByRank(any());
        }

        @Test
        void updatePosition_shouldPutTheTaskAtTheEnd_whenThePreviousOneIsTheLast() {
            givenTaskForChange();
            givenPrevious();
            when(taskRepository.findNextRank(project, "002000")).thenReturn(Optional.empty());

            updatePosition(previous.getUuid());

            verify(taskRepository).updateRank(task, "003000");
        }

        @Test
        void updatePosition_shouldPutTheTaskAtTheTop_whenThePreviousOneIsMissing() {
            givenTaskForChange();
            when(taskRepository.findFirstRank(project)).thenReturn(Optional.of("002000"));

            updatePosition(null);

            verify(taskRepository).updateRank(task, "001000");
        }

        @Test
        void updatePosition_shouldChangeNothing_whenThePreviousTaskIsTheTaskItself() {
            givenTaskForChange();

            updatePosition(TASK_UUID);

            verify(taskRepository, never()).updateRank(any(), any());
        }

        @Test
        void updatePosition_shouldRebalanceTheRanksInTheNewOrder_whenTheRankIsTooLong() {
            Task next = task(todo, 3, "002000000001");
            givenTaskForChange();
            givenPrevious();
            when(taskRepository.findNextRank(project, "002000")).thenReturn(Optional.of(next.getRank()));
            when(taskRepository.findByProjectOrderByRank(project)).thenReturn(List.of(task, previous, next));

            updatePosition(previous.getUuid());

            verify(taskRepository).updateRank(previous, "001000");
            verify(taskRepository).updateRank(task, "002000");
            verify(taskRepository).updateRank(next, "003000");
        }

        @Test
        void updatePosition_shouldRebalanceWithTheTaskAtTheTop_whenTheRankIsTooLongAndThePreviousOneIsMissing() {
            Task first = task(todo, 3, "000000000001");
            givenTaskForChange();
            when(taskRepository.findFirstRank(project)).thenReturn(Optional.of(first.getRank()));
            when(taskRepository.findByProjectOrderByRank(project)).thenReturn(List.of(first, task));

            updatePosition(null);

            verify(taskRepository).updateRank(task, "001000");
            verify(taskRepository).updateRank(first, "002000");
        }

        @Test
        void updatePosition_shouldThrowTaskNotFoundException_whenThePreviousTaskIsNotInTheProject() {
            givenTaskForChange();
            when(taskRepository.findByProjectAndUuidAndDeletedOnIsNull(project, previous.getUuid()))
                    .thenReturn(Optional.empty());

            assertError(() -> updatePosition(previous.getUuid()), TaskNotFoundException.class,
                    TaskduleExceptionCodes.Model.Task.NOT_FOUND);
            verify(taskRepository, never()).updateRank(any(), any());
        }

        private void givenPrevious() {
            when(taskRepository.findByProjectAndUuidAndDeletedOnIsNull(project, previous.getUuid()))
                    .thenReturn(Optional.of(previous));
        }

        private void updatePosition(String afterTaskUuid) {
            taskService.updatePosition(PROJECT_UUID, TASK_UUID,
                    new TaskPositionUpdateRequestDTO().afterTaskId(afterTaskUuid));
        }
    }

    @Nested
    class DeleteTask {

        @Test
        void deleteTask_shouldMarkTheTaskAsDeleted_whenTheUserIsItsAuthor() {
            givenTaskForChange();
            when(accountService.getCurrentIdentityId()).thenReturn(AUTHOR_ID);

            taskService.deleteTask(PROJECT_UUID, TASK_UUID);

            assertThat(task.getDeletedOn()).isNotNull();
            assertThat(task.getDeletedBy()).isEqualTo(AUTHOR_ID);
        }

        @Test
        void deleteTask_shouldMarkTheTaskAsDeleted_whenTheUserIsAProjectAdmin() {
            givenTaskForChange();
            when(accountService.getCurrentIdentityId()).thenReturn("identity-admin");
            when(projectAccessService.getRole(project)).thenReturn(ProjectRole.ADMIN);

            taskService.deleteTask(PROJECT_UUID, TASK_UUID);

            assertThat(task.getDeletedOn()).isNotNull();
            assertThat(task.getDeletedBy()).isEqualTo("identity-admin");
        }

        @Test
        void deleteTask_shouldThrowForbiddenAndKeepTheTask_whenTheUserIsAnotherMember() {
            givenTaskForChange();
            when(accountService.getCurrentIdentityId()).thenReturn("identity-member");
            when(projectAccessService.getRole(project)).thenReturn(ProjectRole.MEMBER);

            assertError(() -> taskService.deleteTask(PROJECT_UUID, TASK_UUID), TaskDeletionForbiddenException.class,
                    TaskduleExceptionCodes.Model.Task.DELETION_FORBIDDEN);
            assertThat(task).extracting(Task::getDeletedOn, Task::getDeletedBy).containsOnlyNulls();
        }
    }

    private void givenTaskForChange() {
        when(projectAccessService.getVisibleProjectWithLock(PROJECT_UUID)).thenReturn(project);
        when(taskRepository.findByProjectAndUuidAndDeletedOnIsNull(project, TASK_UUID)).thenReturn(Optional.of(task));
    }

    private void givenDetail() {
        when(taskMapper.toDetailDto(task, null, null)).thenReturn(DETAIL);
    }

    private void verifyFlushedBeforeMapping() {
        InOrder inOrder = inOrder(taskRepository, taskMapper);
        inOrder.verify(taskRepository).flush();
        inOrder.verify(taskMapper).toDetailDto(task, null, null);
    }

    private static void assertError(ThrowingCallable call, Class<? extends ApplicationException> type,
                                    String errorCode) {
        assertThatThrownBy(call).isInstanceOfSatisfying(type,
                ex -> assertThat(ex.getErrorCode()).isEqualTo(errorCode));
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
