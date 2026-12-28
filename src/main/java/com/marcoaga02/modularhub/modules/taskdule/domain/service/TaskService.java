package com.marcoaga02.modularhub.modules.taskdule.domain.service;

import com.marcoaga02.modularhub.core.domain.model.User;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskCreateRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskCriteriaDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskListResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.task.TaskAssigneeNotMemberException;
import com.marcoaga02.modularhub.modules.taskdule.api.mapper.TaskMapper;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.Project;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.ProjectMember;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.Task;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.ProjectMemberRepository;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.TaskRepository;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.WorkflowStateRepository;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.specification.TaskSpecification;
import com.marcoaga02.modularhub.modules.taskdule.util.constant.TaskConstants;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.IntStream;

@Service
public class TaskService {

    private static final LexoRank RANKS = new LexoRank(TaskConstants.RANK_WIDTH, TaskConstants.RANK_STEP,
            TaskConstants.RANK_MAX_LENGTH);

    private final TaskRepository taskRepository;

    private final ProjectAccessService projectAccessService;

    private final WorkflowStateRepository workflowStateRepository;

    private final ProjectMemberRepository projectMemberRepository;

    private final TaskMapper taskMapper;

    public TaskService(TaskRepository taskRepository, ProjectAccessService projectAccessService,
                       WorkflowStateRepository workflowStateRepository,
                       ProjectMemberRepository projectMemberRepository, TaskMapper taskMapper) {
        this.taskRepository = taskRepository;
        this.projectAccessService = projectAccessService;
        this.workflowStateRepository = workflowStateRepository;
        this.projectMemberRepository = projectMemberRepository;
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

        return new TaskListResponseDTO().total(taskRepository.countByProject(project)).tasks(tasks);
    }

    @Transactional
    public TaskResponseDTO createTask(String projectUuid, TaskCreateRequestDTO dto) {
        Project project = projectAccessService.getVisibleProjectWithLock(projectUuid);
        dto.setName(dto.getName().strip());

        Task task = taskMapper.toEntity(dto);
        task.setProject(project);
        task.setNumber(nextNumber(project));
        task.setState(workflowStateRepository.findByProjectAndInitialStateTrue(project).orElseThrow());
        task.setRank(nextRank(project));
        if (dto.getAssigneeId() != null) {
            task.setAssignee(findMemberOrElseThrow(project, dto.getAssigneeId()));
        }

        return taskMapper.toDto(taskRepository.save(task));
    }

    private User findMemberOrElseThrow(Project project, String userUuid) {
        return projectMemberRepository.findByProjectAndUser_Uuid(project, userUuid)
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
        IntStream.range(0, tasks.size()).forEach(index -> tasks.get(index).setRank(ranks.get(index)));

        return ranks.getLast();
    }
}
