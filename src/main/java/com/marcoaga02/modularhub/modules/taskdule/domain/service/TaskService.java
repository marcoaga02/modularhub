package com.marcoaga02.modularhub.modules.taskdule.domain.service;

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
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskPriorityUpdateRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskStateUpdateRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.task.TaskAssigneeNotMemberException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.task.TaskDeletionForbiddenException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.task.TaskNotFoundException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.task.TaskTransitionNotAllowedException;
import com.marcoaga02.modularhub.modules.taskdule.api.mapper.TaskMapper;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.Project;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.ProjectMember;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.ProjectRole;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.Task;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.WorkflowState;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.ProjectMemberRepository;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.TaskRepository;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.WorkflowStateRepository;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.specification.TaskSpecification;
import com.marcoaga02.modularhub.modules.taskdule.util.constant.TaskConstants;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

@Service
public class TaskService {

    private static final LexoRank RANKS = new LexoRank(TaskConstants.RANK_WIDTH, TaskConstants.RANK_STEP,
            TaskConstants.RANK_MAX_LENGTH);

    private final TaskRepository taskRepository;

    private final ProjectAccessService projectAccessService;

    private final WorkflowStateRepository workflowStateRepository;

    private final ProjectMemberRepository projectMemberRepository;

    private final UserRepository userRepository;

    private final AccountService accountService;

    private final TaskMapper taskMapper;

    public TaskService(TaskRepository taskRepository, ProjectAccessService projectAccessService,
                       WorkflowStateRepository workflowStateRepository,
                       ProjectMemberRepository projectMemberRepository, UserRepository userRepository,
                       AccountService accountService, TaskMapper taskMapper) {
        this.taskRepository = taskRepository;
        this.projectAccessService = projectAccessService;
        this.workflowStateRepository = workflowStateRepository;
        this.projectMemberRepository = projectMemberRepository;
        this.userRepository = userRepository;
        this.accountService = accountService;
        this.taskMapper = taskMapper;
    }

    @Transactional(readOnly = true)
    public TaskListResponseDTO getTasks(String projectUuid, TaskCriteriaDTO criteria) {
        Project project = projectAccessService.getVisibleProject(projectUuid);

        List<TaskResponseDTO> tasks = taskRepository
                .findAll(TaskSpecification.byCriteria(project, criteria), Sort.by("rank"))
                .stream()
                .map(taskMapper::toDto)
                .toList();

        return new TaskListResponseDTO().total(taskRepository.countByProjectAndDeletedOnIsNull(project)).tasks(tasks);
    }

    @Transactional(readOnly = true)
    public TaskDetailResponseDTO getTask(String projectUuid, String taskUuid) {
        return toDetailDto(findTaskOrElseThrow(projectAccessService.getVisibleProject(projectUuid), taskUuid));
    }

    @Transactional
    public TaskResponseDTO createTask(String projectUuid, TaskCreateRequestDTO dto) {
        Project project = projectAccessService.getVisibleProjectWithLock(projectUuid);
        dto.setName(dto.getName().strip());
        dto.setDescription(blankToNull(dto.getDescription()));

        Task task = taskMapper.toEntity(dto);
        task.setProject(project);
        task.setNumber(nextNumber(project));
        task.setState(workflowStateRepository.findByProjectAndInitialStateTrue(project).orElseThrow());
        task.setRank(nextRank(project));
        task.setAssignee(findAssignee(project, dto.getAssigneeId()));

        return taskMapper.toDto(taskRepository.save(task));
    }

    @Transactional
    public TaskDetailResponseDTO updateName(String projectUuid, String taskUuid, TaskNameUpdateRequestDTO dto) {
        Task task = findTaskForChange(projectUuid, taskUuid);

        task.setName(dto.getName().strip());

        return flushAndMap(task);
    }

    @Transactional
    public TaskDetailResponseDTO updateDescription(String projectUuid, String taskUuid,
                                                   TaskDescriptionUpdateRequestDTO dto) {
        Task task = findTaskForChange(projectUuid, taskUuid);

        task.setDescription(blankToNull(dto.getDescription()));

        return flushAndMap(task);
    }

    @Transactional
    public TaskDetailResponseDTO updatePriority(String projectUuid, String taskUuid, TaskPriorityUpdateRequestDTO dto) {
        Task task = findTaskForChange(projectUuid, taskUuid);

        task.setPriority(taskMapper.toPriority(dto.getPriority()));

        return flushAndMap(task);
    }

    @Transactional
    public TaskDetailResponseDTO updateState(String projectUuid, String taskUuid, TaskStateUpdateRequestDTO dto) {
        Task task = findTaskForChange(projectUuid, taskUuid);
        WorkflowState current = task.getState();
        WorkflowState target = WorkflowRules.findStateOrElseThrow(
                workflowStateRepository.findByProjectOrderByPosition(task.getProject()), dto.getStateId());

        if (!target.equals(current) && !current.getTargets().contains(target)) {
            throw new TaskTransitionNotAllowedException(current.getUuid(), target.getUuid());
        }

        task.setState(target);

        return flushAndMap(task);
    }

    @Transactional
    public TaskDetailResponseDTO updateAssignee(String projectUuid, String taskUuid, TaskAssigneeUpdateRequestDTO dto) {
        Task task = findTaskForChange(projectUuid, taskUuid);

        task.setAssignee(findAssignee(task.getProject(), dto.getAssigneeId()));

        return flushAndMap(task);
    }

    @Transactional
    public void updatePosition(String projectUuid, String taskUuid, TaskPositionUpdateRequestDTO dto) {
        Task task = findTaskForChange(projectUuid, taskUuid);
        String previousUuid = dto.getAfterTaskId();

        if (taskUuid.equals(previousUuid)) {
            return;
        }

        Project project = task.getProject();
        Task previous = previousUuid == null ? null : findTaskOrElseThrow(project, previousUuid);
        String rank = rankAfter(project, previous);

        if (RANKS.needsRebalance(rank)) {
            List<Task> tasks = new ArrayList<>(taskRepository.findByProjectOrderByRank(project));
            tasks.remove(task);
            tasks.add(tasks.indexOf(previous) + 1, task);
            updateRanks(tasks, RANKS.rebalance(tasks.size()));
        } else {
            taskRepository.updateRank(task, rank);
        }
    }

    @Transactional
    public void deleteTask(String projectUuid, String taskUuid) {
        Task task = findTaskForChange(projectUuid, taskUuid);
        String identityId = accountService.getCurrentIdentityId();

        if (!identityId.equals(task.getCreatedBy())
                && projectAccessService.getRole(task.getProject()) != ProjectRole.ADMIN) {
            throw new TaskDeletionForbiddenException(taskUuid);
        }

        task.setDeletedBy(identityId);
        task.setDeletedOn(OffsetDateTime.now());
    }

    private Task findTaskForChange(String projectUuid, String taskUuid) {
        return findTaskOrElseThrow(projectAccessService.getVisibleProjectWithLock(projectUuid), taskUuid);
    }

    private Task findTaskOrElseThrow(Project project, String taskUuid) {
        return taskRepository.findByProjectAndUuidAndDeletedOnIsNull(project, taskUuid)
                .orElseThrow(() -> new TaskNotFoundException(taskUuid));
    }

    private TaskDetailResponseDTO flushAndMap(Task task) {
        taskRepository.flush();

        return toDetailDto(task);
    }

    private TaskDetailResponseDTO toDetailDto(Task task) {
        return taskMapper.toDetailDto(task, findUser(task.getCreatedBy()), findUser(task.getUpdatedBy()));
    }

    private User findUser(String identityId) {
        return Optional.ofNullable(identityId).flatMap(userRepository::findByIdentityId).orElse(null);
    }

    private User findAssignee(Project project, String userUuid) {
        return userUuid == null ? null : findMemberOrElseThrow(project, userUuid);
    }

    private static String blankToNull(String text) {
        return StringUtils.hasText(text) ? text : null;
    }

    private User findMemberOrElseThrow(Project project, String userUuid) {
        return projectMemberRepository.findByProjectAndUserUuid(project, userUuid)
                .map(ProjectMember::getUser)
                .orElseThrow(() -> new TaskAssigneeNotMemberException(userUuid));
    }

    private static int nextNumber(Project project) {
        project.setLastTaskNumber(project.getLastTaskNumber() + 1);
        return project.getLastTaskNumber();
    }

    private String nextRank(Project project) {
        String rank = taskRepository.findLastRank(project).map(RANKS::after).orElseGet(RANKS::initial);

        if (!RANKS.needsRebalance(rank)) {
            return rank;
        }

        List<Task> tasks = taskRepository.findByProjectOrderByRank(project);
        List<String> ranks = RANKS.rebalance(tasks.size() + 1);
        updateRanks(tasks, ranks);

        return ranks.getLast();
    }

    private String rankAfter(Project project, Task previous) {
        String lower = previous == null ? null : previous.getRank();
        Optional<String> upper = previous == null
                ? taskRepository.findFirstRank(project)
                : taskRepository.findNextRank(project, lower);

        return upper.map(rank -> RANKS.between(lower, rank)).orElseGet(() -> RANKS.after(lower));
    }

    private void updateRanks(List<Task> tasks, List<String> ranks) {
        IntStream.range(0, tasks.size()).forEach(index -> taskRepository.updateRank(tasks.get(index), ranks.get(index)));
    }
}
