package com.marcoaga02.modularhub.modules.taskdule.domain.service;

import com.marcoaga02.modularhub.core.domain.model.User;
import com.marcoaga02.modularhub.core.domain.repository.UserRepository;
import com.marcoaga02.modularhub.core.domain.service.AccountService;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.ProjectMemberCandidateResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.ProjectMemberCreateRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.ProjectMemberResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.ProjectMemberUpdateRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.member.LastProjectAdminException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.member.ProjectMemberAlreadyExistsException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.member.ProjectMemberNotEligibleException;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.member.ProjectMemberNotFoundException;
import com.marcoaga02.modularhub.modules.taskdule.api.mapper.ProjectMemberMapper;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.Project;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.ProjectMember;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.ProjectPermission;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.ProjectRole;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.ProjectMemberRepository;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.TaskRepository;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.specification.ProjectCandidateSpecification;
import com.marcoaga02.modularhub.modules.taskdule.util.constant.TaskdulePermissions;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

@Service
public class ProjectMemberService {

    private static final Sort BY_NAME = Sort.by("lastname", "firstname", "username");

    private final ProjectMemberRepository projectMemberRepository;

    private final TaskRepository taskRepository;

    private final UserRepository userRepository;

    private final ProjectMemberMapper projectMemberMapper;

    private final ProjectAccessService projectAccessService;

    private final ProjectRoleService projectRoleService;

    private final AccountService accountService;

    public ProjectMemberService(ProjectMemberRepository projectMemberRepository, TaskRepository taskRepository,
                                UserRepository userRepository, ProjectMemberMapper projectMemberMapper,
                                ProjectAccessService projectAccessService, ProjectRoleService projectRoleService,
                                AccountService accountService) {
        this.projectMemberRepository = projectMemberRepository;
        this.taskRepository = taskRepository;
        this.userRepository = userRepository;
        this.projectMemberMapper = projectMemberMapper;
        this.projectAccessService = projectAccessService;
        this.projectRoleService = projectRoleService;
        this.accountService = accountService;
    }

    @Transactional(readOnly = true)
    public List<ProjectMemberResponseDTO> getMembers(String projectUuid) {
        return projectMemberRepository.findMembers(projectAccessService.getVisibleProject(projectUuid)).stream()
                .map(projectMemberMapper::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ProjectMemberCandidateResponseDTO> getCandidates(String projectUuid) {
        Project project = projectAccessService.getAuthorizedProject(projectUuid, ProjectPermission.MEMBER_MANAGE);

        return userRepository.findAll(ProjectCandidateSpecification.byProject(project), BY_NAME).stream()
                .map(projectMemberMapper::toCandidateDto)
                .toList();
    }

    @Transactional
    public void addInitialAdmins(Project project) {
        ProjectRole admin = projectRoleService.getAdminRole();
        List<User> joiningUsers = userRepository
                .findAll(ProjectCandidateSpecification.byPermission(TaskdulePermissions.PROJECT_JOIN_ALL));

        projectMemberRepository.saveAll(Stream.concat(Stream.of(findCurrentUser()), joiningUsers.stream())
                .distinct()
                .map(user -> newMember(project, user, admin))
                .toList());
    }

    @Transactional
    public void joinProject(String projectUuid) {
        Project project = projectAccessService.getJoinableProjectWithLock(projectUuid);

        projectMemberRepository.save(newMember(project, findCurrentUser(), projectRoleService.getAdminRole()));
    }

    @Transactional
    public void removeAllMembers(Project project) {
        projectMemberRepository.deleteByProject(project);
    }

    @Transactional
    public List<ProjectMemberResponseDTO> addMembers(String projectUuid, ProjectMemberCreateRequestDTO dto) {
        Project project = findProjectForChange(projectUuid);
        Set<String> userUuids = dto.getUserIds();

        if (projectMemberRepository.existsByProjectAndUserUuidIn(project, userUuids)) {
            throw new ProjectMemberAlreadyExistsException(userUuids);
        }

        List<User> users = userRepository.findAll(ProjectCandidateSpecification.byUuids(project, userUuids), BY_NAME);
        if (users.size() != userUuids.size()) {
            throw new ProjectMemberNotEligibleException(userUuids);
        }

        ProjectRole role = projectRoleService.getRole(dto.getRoleId());
        if (role.isAdmin()) {
            projectAccessService.requireAdmin(project);
        }

        List<ProjectMember> members = users.stream().map(user -> newMember(project, user, role)).toList();

        return projectMemberRepository.saveAll(members).stream()
                .map(projectMemberMapper::toDto)
                .toList();
    }

    @Transactional
    public ProjectMemberResponseDTO updateMember(String projectUuid, String userUuid,
                                                 ProjectMemberUpdateRequestDTO dto) {
        ProjectMember member = findMemberForChange(projectUuid, userUuid);
        ProjectRole role = projectRoleService.getRole(dto.getRoleId());

        if (role.isAdmin() || member.getRole().isAdmin()) {
            projectAccessService.requireAdmin(member.getProject());
        }
        if (!role.isAdmin()) {
            requireAnotherActiveAdminIfAdmin(member);
        }

        member.setRole(role);

        return projectMemberMapper.toDto(member);
    }

    @Transactional
    public void removeMember(String projectUuid, String userUuid) {
        ProjectMember member = findMemberForChange(projectUuid, userUuid);

        if (member.getRole().isAdmin()) {
            projectAccessService.requireAdmin(member.getProject());
        }
        requireAnotherActiveAdminIfAdmin(member);

        taskRepository.unassign(member.getProject(), member.getUser());
        projectMemberRepository.delete(member);
    }

    private User findCurrentUser() {
        return userRepository.findByIdentityId(accountService.getCurrentIdentityId()).orElseThrow();
    }

    private Project findProjectForChange(String projectUuid) {
        return projectAccessService.getAuthorizedProjectWithLock(projectUuid, ProjectPermission.MEMBER_MANAGE);
    }

    private ProjectMember findMemberForChange(String projectUuid, String userUuid) {
        Project project = findProjectForChange(projectUuid);

        return projectMemberRepository.findByProjectAndUserUuid(project, userUuid)
                .orElseThrow(() -> new ProjectMemberNotFoundException(userUuid));
    }

    private void requireAnotherActiveAdminIfAdmin(ProjectMember member) {
        if (member.getRole().isAdmin()
                && !projectMemberRepository.existsAnotherActiveAdmin(member.getProject(), member)) {
            throw new LastProjectAdminException(member.getUser().getUuid());
        }
    }

    private static ProjectMember newMember(Project project, User user, ProjectRole role) {
        ProjectMember member = new ProjectMember();
        member.setProject(project);
        member.setUser(user);
        member.setRole(role);
        return member;
    }
}
