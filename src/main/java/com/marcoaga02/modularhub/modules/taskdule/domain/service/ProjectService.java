package com.marcoaga02.modularhub.modules.taskdule.domain.service;

import com.marcoaga02.modularhub.core.domain.service.AccountService;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.ProjectCreateRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.ProjectCriteriaDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.ProjectResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.ProjectUpdateRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.project.ProjectAlreadyExistsException;
import com.marcoaga02.modularhub.modules.taskdule.api.mapper.ProjectMapper;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.Project;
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
        Map<Project, ProjectRole> roles = projectAccessService.getRoles(projects.getContent());

        return projects.map(project -> projectMapper.toDto(project, roles.get(project)));
    }

    @Transactional(readOnly = true)
    public ProjectResponseDTO getProject(String uuid) {
        Project project = projectAccessService.getVisibleProject(uuid);

        return projectMapper.toDto(project, projectAccessService.getRole(project));
    }

    @Transactional
    public ProjectResponseDTO createProject(ProjectCreateRequestDTO dto) {
        dto.setName(dto.getName().strip());

        if (projectRepository.existsByNameIgnoreCaseAndDeletedOnIsNull(dto.getName())) {
            throw ProjectAlreadyExistsException.name(dto.getName());
        }

        if (projectRepository.existsByCode(dto.getCode())) {
            throw ProjectAlreadyExistsException.code(dto.getCode());
        }

        Project project = new Project();
        projectMapper.updateEntity(dto, project);
        Project saved = projectRepository.saveAndFlush(project);
        workflowService.copyDefaultWorkflow(saved, accountService.getCurrentLanguage());
        projectMemberService.addCurrentUserAsAdmin(saved);

        return projectMapper.toDto(saved, ProjectRole.ADMIN);
    }

    @Transactional
    public ProjectResponseDTO updateProject(String uuid, ProjectUpdateRequestDTO dto) {
        Project project = projectAccessService.getManageableProject(uuid);
        dto.setName(dto.getName().strip());

        if (projectRepository.existsByNameIgnoreCaseAndDeletedOnIsNullAndUuidNot(dto.getName(), uuid)) {
            throw ProjectAlreadyExistsException.name(dto.getName());
        }

        projectMapper.updateEntity(dto, project);

        return projectMapper.toDto(project, ProjectRole.ADMIN);
    }

    @Transactional
    public void deleteProject(String uuid) {
        Project project = projectAccessService.getManageableProject(uuid);

        project.setDeletedBy(accountService.getCurrentIdentityId());
        project.setDeletedOn(OffsetDateTime.now());
    }
}
