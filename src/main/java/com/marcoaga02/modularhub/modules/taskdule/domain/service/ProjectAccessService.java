package com.marcoaga02.modularhub.modules.taskdule.domain.service;

import com.marcoaga02.modularhub.core.domain.service.AccountService;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.project.ProjectAdminRequiredException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.project.ProjectNotFoundException;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.Project;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.ProjectMember;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.ProjectRole;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.ProjectMemberRepository;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.ProjectRepository;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.specification.ProjectSpecification;
import com.marcoaga02.modularhub.modules.taskdule.security.ProjectPermissions;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class ProjectAccessService {

    private final ProjectRepository projectRepository;

    private final ProjectMemberRepository projectMemberRepository;

    private final ProjectPermissions projectPermissions;

    private final AccountService accountService;

    public ProjectAccessService(ProjectRepository projectRepository, ProjectMemberRepository projectMemberRepository,
                                ProjectPermissions projectPermissions, AccountService accountService) {
        this.projectRepository = projectRepository;
        this.projectMemberRepository = projectMemberRepository;
        this.projectPermissions = projectPermissions;
        this.accountService = accountService;
    }

    public Specification<Project> visibleProjects() {
        if (projectPermissions.canManageAllProjects()) {
            return Specification.unrestricted();
        }

        return ProjectSpecification.hasMember(accountService.getCurrentIdentityId());
    }

    public Project getVisibleProject(String uuid) {
        return requireMember(findOrElseThrow(uuid));
    }

    public Project getVisibleProjectWithLock(String uuid) {
        return requireMember(findWithLockOrElseThrow(uuid));
    }

    public Project getManageableProject(String uuid) {
        return requireAdmin(findOrElseThrow(uuid));
    }

    public Project getManageableProjectWithLock(String uuid) {
        return requireAdmin(findWithLockOrElseThrow(uuid));
    }

    public ProjectRole getRole(Project project) {
        if (projectPermissions.canManageAllProjects()) {
            return ProjectRole.ADMIN;
        }

        return projectMemberRepository.findRole(project, accountService.getCurrentIdentityId())
                .orElseThrow(() -> new ProjectNotFoundException(project.getUuid()));
    }

    public Map<Project, ProjectRole> getRoles(Collection<Project> projects) {
        if (projectPermissions.canManageAllProjects()) {
            return projects.stream().collect(Collectors.toMap(Function.identity(), project -> ProjectRole.ADMIN));
        }

        return projectMemberRepository
                .findByProjectInAndUser_IdentityId(projects, accountService.getCurrentIdentityId())
                .stream()
                .collect(Collectors.toMap(ProjectMember::getProject, ProjectMember::getRole));
    }

    private Project findOrElseThrow(String uuid) {
        return projectRepository.findByUuidAndDeletedOnIsNull(uuid)
                .orElseThrow(() -> new ProjectNotFoundException(uuid));
    }

    private Project findWithLockOrElseThrow(String uuid) {
        return projectRepository.findWithLockByUuidAndDeletedOnIsNull(uuid)
                .orElseThrow(() -> new ProjectNotFoundException(uuid));
    }

    private Project requireMember(Project project) {
        getRole(project);

        return project;
    }

    private Project requireAdmin(Project project) {
        if (getRole(project) != ProjectRole.ADMIN) {
            throw new ProjectAdminRequiredException(project.getUuid());
        }

        return project;
    }
}
