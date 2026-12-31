package com.marcoaga02.modularhub.modules.taskdule.domain.service;

import com.marcoaga02.modularhub.core.domain.service.AccountService;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.JoinableProjectResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.ProjectCreateRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.ProjectCriteriaDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.ProjectResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.ProjectUpdateRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.project.ProjectAlreadyExistsException;
import com.marcoaga02.modularhub.modules.taskdule.api.mapper.ProjectMapper;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.Project;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.ProjectPermission;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.ProjectRole;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.ProjectRepository;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.specification.ProjectSpecification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.Map;

@Service
public class ProjectService {

    private final ProjectRepository projectRepository;

    private final ProjectMapper projectMapper;

    private final AccountService accountService;

    private final WorkflowService workflowService;

    private final ProjectAccessService projectAccessService;

    private final ProjectMemberService projectMemberService;

    public ProjectService(ProjectRepository projectRepository, ProjectMapper projectMapper,
                          AccountService accountService, WorkflowService workflowService,
                          ProjectAccessService projectAccessService, ProjectMemberService projectMemberService) {
        this.projectRepository = projectRepository;
        this.projectMapper = projectMapper;
        this.accountService = accountService;
        this.workflowService = workflowService;
        this.projectAccessService = projectAccessService;
        this.projectMemberService = projectMemberService;
    }

    @Transactional(readOnly = true)
    public Page<ProjectResponseDTO> getAllProjects(ProjectCriteriaDTO criteria, Pageable pageable) {
        Page<Project> projects = projectRepository.findAll(
                ProjectSpecification.byCriteria(criteria).and(projectAccessService.visibleProjects()), pageable);
        Map<Project, ProjectRole> roles = projectAccessService.getCurrentUserRoles(projects.getContent());

        return projects.map(project -> projectMapper.toDto(project, roles.get(project)));
    }

    @Transactional(readOnly = true)
    public Page<JoinableProjectResponseDTO> getJoinableProjects(ProjectCriteriaDTO criteria, Pageable pageable) {
        return projectRepository.findAll(
                        ProjectSpecification.byCriteria(criteria).and(projectAccessService.joinableProjects()), pageable)
                .map(projectMapper::toJoinableDto);
    }

    @Transactional(readOnly = true)
    public ProjectResponseDTO getProject(String uuid) {
        return toDto(projectAccessService.getVisibleProject(uuid));
    }

    @Transactional
    public ProjectResponseDTO createProject(ProjectCreateRequestDTO dto) {
        String name = dto.getName().strip();
        dto.setName(name);

        if (projectRepository.existsByNameIgnoreCaseAndDeletedOnIsNull(name)) {
            throw ProjectAlreadyExistsException.name(name);
        }

        if (projectRepository.existsByCode(dto.getCode())) {
            throw ProjectAlreadyExistsException.code(dto.getCode());
        }

        Project project = new Project();
        projectMapper.updateEntity(dto, project);
        Project saved = projectRepository.saveAndFlush(project);
        workflowService.copyDefaultWorkflow(saved, accountService.getCurrentLanguage());
        projectMemberService.addInitialAdmins(saved);

        return toDto(saved);
    }

    @Transactional
    public ProjectResponseDTO updateProject(String uuid, ProjectUpdateRequestDTO dto) {
        Project project = projectAccessService.getAuthorizedProject(uuid, ProjectPermission.PROJECT_UPDATE);
        String name = dto.getName().strip();
        dto.setName(name);

        if (projectRepository.existsByNameIgnoreCaseAndDeletedOnIsNullAndUuidNot(name, uuid)) {
            throw ProjectAlreadyExistsException.name(name);
        }

        projectMapper.updateEntity(dto, project);

        return toDto(project);
    }

    @Transactional
    public void deleteProject(String uuid) {
        Project project = projectAccessService.getAdministeredProjectWithLock(uuid);

        projectMemberService.removeAllMembers(project);
        project.setDeletedBy(accountService.getCurrentIdentityId());
        project.setDeletedOn(OffsetDateTime.now());
    }

    private ProjectResponseDTO toDto(Project project) {
        return projectMapper.toDto(project, projectAccessService.getCurrentUserRole(project));
    }
}
