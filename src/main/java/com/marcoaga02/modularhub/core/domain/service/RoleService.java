package com.marcoaga02.modularhub.core.domain.service;

import com.marcoaga02.modularhub.core.api.dto.RoleCreateRequestDTO;
import com.marcoaga02.modularhub.core.api.dto.RoleResponseDTO;
import com.marcoaga02.modularhub.core.api.dto.RoleSummaryDTO;
import com.marcoaga02.modularhub.core.api.dto.RoleUpdateRequestDTO;
import com.marcoaga02.modularhub.core.api.exception.role.RoleInUseException;
import com.marcoaga02.modularhub.core.api.exception.role.RoleNotFoundException;
import com.marcoaga02.modularhub.core.api.exception.role.RolePermissionOutsideNamespaceException;
import com.marcoaga02.modularhub.core.api.exception.role.SystemRoleNotEditableException;
import com.marcoaga02.modularhub.core.api.exception.role.UnknownPermissionException;
import com.marcoaga02.modularhub.core.api.exception.role.UnknownRoleNamespaceException;
import com.marcoaga02.modularhub.core.api.mapper.RoleMapper;
import com.marcoaga02.modularhub.core.domain.model.Role;
import com.marcoaga02.modularhub.core.domain.repository.RoleRepository;
import com.marcoaga02.modularhub.core.domain.repository.RoleUserCount;
import com.marcoaga02.modularhub.core.domain.repository.UserRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class RoleService {

    private static final Sort CREATION_ORDER = Sort.by("id");

    private static final Comparator<Role> SYSTEM_BY_CODE_FIRST = Comparator
            .comparing(Role::getCode, Comparator.nullsLast(Comparator.naturalOrder()));

    private final RoleRepository roleRepository;

    private final UserRepository userRepository;

    private final RoleMapper roleMapper;

    private final PermissionService permissionService;

    private final AccountService accountService;

    public RoleService(RoleRepository roleRepository,
                       UserRepository userRepository,
                       RoleMapper roleMapper,
                       PermissionService permissionService,
                       AccountService accountService) {
        this.roleRepository = roleRepository;
        this.userRepository = userRepository;
        this.roleMapper = roleMapper;
        this.permissionService = permissionService;
        this.accountService = accountService;
    }

    @Transactional(readOnly = true)
    public List<RoleSummaryDTO> getAssignableRoles() {
        boolean canAssignAdmin = accountService.isCurrentUserAdmin();

        return roleRepository.findAll(CREATION_ORDER).stream()
                .filter(role -> canAssignAdmin || !role.isAdmin())
                .sorted(SYSTEM_BY_CODE_FIRST)
                .map(roleMapper::toSummary)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<RoleResponseDTO> getAllRoles() {
        Map<String, Long> userCounts = userRepository.countUsersByRole().stream()
                .collect(Collectors.toMap(RoleUserCount::roleUuid, RoleUserCount::userCount));

        return roleRepository.findAll(CREATION_ORDER).stream()
                .sorted(SYSTEM_BY_CODE_FIRST)
                .map(role -> toResponse(role, userCounts.getOrDefault(role.getUuid(), 0L)))
                .toList();
    }

    @Transactional(readOnly = true)
    public RoleResponseDTO getRoleByUuid(String uuid) {
        Role role = findRoleByUuid(uuid);

        return toResponse(role, userRepository.countByRolesUuidAndDeletedOnIsNull(uuid));
    }

    @Transactional
    public RoleResponseDTO createRole(RoleCreateRequestDTO request) {
        validateNamespaceExists(request.getNamespace());

        RoleTranslationRules.normalizeTexts(request.getTranslations());

        RoleTranslationRules.checkEveryLanguageOnce(request.getTranslations());
        validatePermissionsAreInCatalog(request.getPermissions());
        validatePermissionsAreInNamespace(request.getNamespace(), request.getPermissions());
        RoleTranslationRules.checkNamesAreFree(request.getTranslations(), roleRepository::findByTranslatedName, null);

        Role role = new Role();
        roleMapper.updateEntity(request, role);

        return toResponse(roleRepository.save(role), 0L);
    }

    @Transactional
    public RoleResponseDTO updateRole(String uuid, RoleUpdateRequestDTO request) {
        Role role = findRoleByUuid(uuid);

        validateRoleIsEditable(role);

        RoleTranslationRules.normalizeTexts(request.getTranslations());

        RoleTranslationRules.checkEveryLanguageOnce(request.getTranslations());
        validatePermissionsAreInCatalog(request.getPermissions());
        validatePermissionsAreInNamespace(role.getNamespace(), request.getPermissions());
        RoleTranslationRules.checkNamesAreFree(request.getTranslations(), roleRepository::findByTranslatedName, uuid);

        roleMapper.updateEntity(request, role);

        return toResponse(role, userRepository.countByRolesUuidAndDeletedOnIsNull(uuid));
    }

    @Transactional
    public void deleteRole(String uuid) {
        Role role = findRoleByUuid(uuid);

        validateRoleIsEditable(role);

        if (userRepository.existsByRolesUuidAndDeletedOnIsNull(uuid)) {
            throw new RoleInUseException(uuid);
        }

        roleRepository.delete(role);
    }

    private static void validateRoleIsEditable(Role role) {
        if (role.isSystem()) {
            throw new SystemRoleNotEditableException(role.getCode());
        }
    }

    private RoleResponseDTO toResponse(Role role, long userCount) {
        RoleResponseDTO responseDTO = roleMapper.toResponse(role);
        responseDTO.setUserCount(userCount);

        if (role.isSystem()) {
            responseDTO.setPermissions(permissionService.getSystemRolePermissions(role.getCode()));
        }

        return responseDTO;
    }

    private void validatePermissionsAreInCatalog(Set<String> permissions) {
        Set<String> unknown = new LinkedHashSet<>(permissions);
        unknown.removeAll(permissionService.getAvailablePermissions());

        if (!unknown.isEmpty()) {
            throw new UnknownPermissionException(unknown);
        }
    }

    private void validateNamespaceExists(String namespace) {
        if (!permissionService.hasNamespace(namespace)) {
            throw new UnknownRoleNamespaceException(namespace);
        }
    }

    private void validatePermissionsAreInNamespace(String namespace, Set<String> permissions) {
        Set<String> outside = new LinkedHashSet<>(permissions);
        outside.removeAll(permissionService.getNamespacePermissions(namespace));

        if (!outside.isEmpty()) {
            throw new RolePermissionOutsideNamespaceException(namespace, outside);
        }
    }

    private Role findRoleByUuid(String uuid) {
        return roleRepository.findByUuid(uuid)
                .orElseThrow(() -> new RoleNotFoundException(uuid));
    }

}
