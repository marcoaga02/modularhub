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
import com.marcoaga02.modularhub.modules.taskdule.domain.model.ProjectRole;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.ProjectMemberRepository;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.TaskRepository;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.specification.ProjectCandidateSpecification;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

@Service
public class ProjectMemberService {

    private static final Sort BY_NAME = Sort.by("lastname", "firstname", "username");

    private final ProjectMemberRepository projectMemberRepository;

    private final TaskRepository taskRepository;

    private final UserRepository userRepository;

    private final ProjectMemberMapper projectMemberMapper;

    private final ProjectAccessService projectAccessService;

    private final AccountService accountService;

    public ProjectMemberService(ProjectMemberRepository projectMemberRepository, TaskRepository taskRepository,
                                UserRepository userRepository, ProjectMemberMapper projectMemberMapper,
                                ProjectAccessService projectAccessService, AccountService accountService) {
        this.projectMemberRepository = projectMemberRepository;
        this.taskRepository = taskRepository;
        this.userRepository = userRepository;
        this.projectMemberMapper = projectMemberMapper;
        this.projectAccessService = projectAccessService;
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
        Project project = projectAccessService.getManageableProject(projectUuid);

        return userRepository.findAll(ProjectCandidateSpecification.byProject(project), BY_NAME).stream()
                .map(projectMemberMapper::toCandidateDto)
                .toList();
    }

    @Transactional
    public void addCurrentUserAsAdmin(Project project) {
        User user = userRepository.findByIdentityId(accountService.getCurrentIdentityId()).orElseThrow();

        projectMemberRepository.save(newMember(project, user, ProjectRole.ADMIN));
    }

    @Transactional
    public List<ProjectMemberResponseDTO> addMembers(String projectUuid, ProjectMemberCreateRequestDTO dto) {
        Project project = projectAccessService.getManageableProjectWithLock(projectUuid);
        Set<String> userUuids = dto.getUserIds();

        if (projectMemberRepository.existsByProjectAndUser_UuidIn(project, userUuids)) {
            throw new ProjectMemberAlreadyExistsException(userUuids);
        }

        List<User> users = userRepository.findAll(ProjectCandidateSpecification.byUuids(project, userUuids), BY_NAME);
        if (users.size() != userUuids.size()) {
            throw new ProjectMemberNotEligibleException(userUuids);
        }

        ProjectRole role = projectMemberMapper.toRole(dto.getRole());
        List<ProjectMember> members = users.stream().map(user -> newMember(project, user, role)).toList();

        return projectMemberRepository.saveAll(members).stream()
                .map(projectMemberMapper::toDto)
                .toList();
    }

    @Transactional
    public ProjectMemberResponseDTO updateMember(String projectUuid, String userUuid,
                                                 ProjectMemberUpdateRequestDTO dto) {
        ProjectMember member = findMemberForChange(projectUuid, userUuid);
        ProjectRole role = projectMemberMapper.toRole(dto.getRole());

        if (role != ProjectRole.ADMIN) {
            requireAnotherActiveAdminIfAdmin(member);
        }

        member.setRole(role);

        return projectMemberMapper.toDto(member);
    }

    @Transactional
    public void removeMember(String projectUuid, String userUuid) {
        ProjectMember member = findMemberForChange(projectUuid, userUuid);

        requireAnotherActiveAdminIfAdmin(member);

        taskRepository.unassign(member.getProject(), member.getUser());
        projectMemberRepository.delete(member);
    }

    private ProjectMember findMemberForChange(String projectUuid, String userUuid) {
        Project project = projectAccessService.getManageableProjectWithLock(projectUuid);

        return projectMemberRepository.findByProjectAndUser_Uuid(project, userUuid)
                .orElseThrow(() -> new ProjectMemberNotFoundException(userUuid));
    }

    private void requireAnotherActiveAdminIfAdmin(ProjectMember member) {
        if (member.getRole() == ProjectRole.ADMIN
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
