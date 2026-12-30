package com.marcoaga02.modularhub.modules.taskdule.domain.service;

import com.marcoaga02.modularhub.core.api.dto.RoleTranslationDTO;
import com.marcoaga02.modularhub.core.api.exception.role.RoleNotFoundException;
import com.marcoaga02.modularhub.core.api.exception.role.SystemRoleNotEditableException;
import com.marcoaga02.modularhub.core.domain.service.RoleTranslationRules;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.ProjectRoleRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.ProjectRoleResponseDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.role.ProjectRoleInUseException;
import com.marcoaga02.modularhub.modules.taskdule.api.mapper.ProjectRoleMapper;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.ProjectRole;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.ProjectMemberRepository;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.ProjectRoleRepository;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.RoleMemberCount;
import com.marcoaga02.modularhub.modules.taskdule.util.constant.ProjectRoleConstants;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class ProjectRoleService {

    private static final Sort CREATION_ORDER = Sort.by("id");

    private final ProjectRoleRepository projectRoleRepository;

    private final ProjectMemberRepository projectMemberRepository;

    private final ProjectRoleMapper projectRoleMapper;

    public ProjectRoleService(ProjectRoleRepository projectRoleRepository,
                              ProjectMemberRepository projectMemberRepository, ProjectRoleMapper projectRoleMapper) {
        this.projectRoleRepository = projectRoleRepository;
        this.projectMemberRepository = projectMemberRepository;
        this.projectRoleMapper = projectRoleMapper;
    }

    @Transactional(readOnly = true)
    public List<ProjectRoleResponseDTO> getAllRoles() {
        Map<String, Long> memberCounts = projectMemberRepository.countMembersByRole().stream()
                .collect(Collectors.toMap(RoleMemberCount::roleUuid, RoleMemberCount::memberCount));

        return projectRoleRepository.findAll(CREATION_ORDER).stream()
                .map(role -> projectRoleMapper.toResponse(role, memberCounts.getOrDefault(role.getUuid(), 0L)))
                .toList();
    }

    @Transactional(readOnly = true)
    public ProjectRole getAdminRole() {
        return projectRoleRepository.findByCode(ProjectRoleConstants.ADMIN_CODE).orElseThrow();
    }

    @Transactional(readOnly = true)
    public ProjectRole getRole(String uuid) {
        return projectRoleRepository.findByUuid(uuid).orElseThrow(() -> new RoleNotFoundException(uuid));
    }

    @Transactional
    public ProjectRoleResponseDTO createRole(ProjectRoleRequestDTO request) {
        checkTranslations(request.getTranslations(), null);

        ProjectRole role = projectRoleMapper.updateEntity(request, new ProjectRole());

        return projectRoleMapper.toResponse(projectRoleRepository.save(role), 0L);
    }

    @Transactional
    public ProjectRoleResponseDTO updateRole(String uuid, ProjectRoleRequestDTO request) {
        ProjectRole role = findEditableRole(uuid);

        checkTranslations(request.getTranslations(), uuid);
        projectRoleMapper.updateEntity(request, role);

        return projectRoleMapper.toResponse(role, projectMemberRepository.countByRole(role));
    }

    @Transactional
    public void deleteRole(String uuid) {
        ProjectRole role = findEditableRole(uuid);
        long memberCount = projectMemberRepository.countByRole(role);

        if (memberCount > 0) {
            throw new ProjectRoleInUseException(uuid, memberCount);
        }

        projectRoleRepository.delete(role);
    }

    private ProjectRole findEditableRole(String uuid) {
        ProjectRole role = getRole(uuid);

        if (role.isSystem()) {
            throw new SystemRoleNotEditableException(role.getCode());
        }

        return role;
    }

    private void checkTranslations(List<RoleTranslationDTO> translations, @Nullable String excludedUuid) {
        RoleTranslationRules.normalizeTexts(translations);
        RoleTranslationRules.checkEveryLanguageOnce(translations);
        RoleTranslationRules.checkNamesAreFree(translations, projectRoleRepository::findByTranslatedName, excludedUuid);
    }
}
