package com.marcoaga02.modularhub.modules.taskdule.domain.service;

import com.marcoaga02.modularhub.core.domain.service.AccountService;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.member.ProjectAlreadyJoinedException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.project.ProjectAdminRequiredException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.project.ProjectNotFoundException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.project.ProjectPermissionRequiredException;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.Project;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.ProjectMember;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.ProjectPermission;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.ProjectRole;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.ProjectMemberRepository;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.ProjectRepository;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.specification.ProjectSpecification;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class ProjectAccessService {

    private final ProjectRepository projectRepository;

    private final ProjectMemberRepository projectMemberRepository;

    private final AccountService accountService;

    public ProjectAccessService(ProjectRepository projectRepository, ProjectMemberRepository projectMemberRepository,
                                AccountService accountService) {
        this.projectRepository = projectRepository;
        this.projectMemberRepository = projectMemberRepository;
        this.accountService = accountService;
    }

    public Specification<Project> visibleProjects() {
        return ProjectSpecification.hasMember(accountService.getCurrentIdentityId());
    }

    public Specification<Project> joinableProjects() {
        return Specification.not(visibleProjects());
    }

    public Project getVisibleProject(String uuid) {
        Project project = findOrElseThrow(uuid);

        if (findCurrentUserRole(project).isEmpty()) {
            throw new ProjectNotFoundException(uuid);
        }

        return project;
    }

    public Project getAuthorizedProject(String uuid, ProjectPermission permission) {
        return requirePermission(findOrElseThrow(uuid), permission);
    }

    public Project getAuthorizedProjectWithLock(String uuid, ProjectPermission permission) {
        return requirePermission(findWithLockOrElseThrow(uuid), permission);
    }

    public Project getAdministeredProjectWithLock(String uuid) {
        Project project = findWithLockOrElseThrow(uuid);

        requireAdmin(project);

        return project;
    }

    public void requireAdmin(Project project) {
        if (!getCurrentUserRole(project).isAdmin()) {
            throw new ProjectAdminRequiredException(project.getUuid());
        }
    }

    public Project getJoinableProjectWithLock(String uuid) {
        Project project = findWithLockOrElseThrow(uuid);

        if (findCurrentUserRole(project).isPresent()) {
            throw new ProjectAlreadyJoinedException(uuid);
        }

        return project;
    }

    public ProjectRole getCurrentUserRole(Project project) {
        return findCurrentUserRole(project).orElseThrow(() -> new ProjectNotFoundException(project.getUuid()));
    }

    public Map<Project, ProjectRole> getCurrentUserRoles(Collection<Project> projects) {
        return projectMemberRepository
                .findByProjectInAndUserIdentityId(projects, accountService.getCurrentIdentityId())
                .stream()
                .collect(Collectors.toMap(ProjectMember::getProject, ProjectMember::getRole));
    }

    private Optional<ProjectRole> findCurrentUserRole(Project project) {
        return projectMemberRepository.findRole(project, accountService.getCurrentIdentityId());
    }

    private Project findOrElseThrow(String uuid) {
        return projectRepository.findByUuidAndDeletedOnIsNull(uuid)
                .orElseThrow(() -> new ProjectNotFoundException(uuid));
    }

    private Project findWithLockOrElseThrow(String uuid) {
        return projectRepository.findWithLockByUuidAndDeletedOnIsNull(uuid)
                .orElseThrow(() -> new ProjectNotFoundException(uuid));
    }

    private Project requirePermission(Project project, ProjectPermission permission) {
        if (!getCurrentUserRole(project).getPermissions().contains(permission)) {
            throw new ProjectPermissionRequiredException(project.getUuid(), permission);
        }

        return project;
    }
}
