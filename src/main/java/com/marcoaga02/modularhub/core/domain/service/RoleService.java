package com.marcoaga02.modularhub.core.domain.service;

import com.marcoaga02.modularhub.core.api.dto.RoleRequestDTO;
import com.marcoaga02.modularhub.core.api.dto.RoleResponseDTO;
import com.marcoaga02.modularhub.core.api.dto.RoleSummaryDTO;
import com.marcoaga02.modularhub.core.api.exception.role.ReservedRoleNameException;
import com.marcoaga02.modularhub.core.api.exception.role.RoleAlreadyExistsException;
import com.marcoaga02.modularhub.core.api.exception.role.RoleInUseException;
import com.marcoaga02.modularhub.core.api.exception.role.RoleNotFoundException;
import com.marcoaga02.modularhub.core.api.exception.role.SystemRoleNotEditableException;
import com.marcoaga02.modularhub.core.api.exception.role.UnknownPermissionException;
import com.marcoaga02.modularhub.core.api.mapper.RoleMapper;
import com.marcoaga02.modularhub.core.domain.model.Role;
import com.marcoaga02.modularhub.core.domain.repository.RoleRepository;
import com.marcoaga02.modularhub.core.domain.repository.UserRepository;
import com.marcoaga02.modularhub.core.util.constant.SecurityConstants;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class RoleService {

    private static final Comparator<Role> SYSTEM_FIRST_THEN_NAME = Comparator
            .comparing(Role::isSystem, Comparator.reverseOrder())
            .thenComparing(Role::getName, String.CASE_INSENSITIVE_ORDER);

    private final RoleRepository roleRepository;

    private final UserRepository userRepository;

    private final RoleMapper roleMapper;

    private final PermissionService permissionService;

    public RoleService(RoleRepository roleRepository,
                       UserRepository userRepository,
                       RoleMapper roleMapper,
                       PermissionService permissionService) {
        this.roleRepository = roleRepository;
        this.userRepository = userRepository;
        this.roleMapper = roleMapper;
        this.permissionService = permissionService;
    }

    @Transactional(readOnly = true)
    public List<RoleSummaryDTO> getAssignableRoles() {
        return roleRepository.findAll().stream()
                .sorted(SYSTEM_FIRST_THEN_NAME)
                .map(roleMapper::toSummary)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<RoleResponseDTO> getAllRoles() {
        return roleRepository.findAll().stream()
                .sorted(SYSTEM_FIRST_THEN_NAME)
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public RoleResponseDTO getRoleByUuid(String uuid) {
        Role role = findRoleByUuid(uuid);

        return toResponse(role);
    }

    @Transactional
    public RoleResponseDTO createRole(RoleRequestDTO request) {
        request.setName(request.getName().strip());

        validateNameIsNotReserved(request.getName());
        validatePermissionsAreInCatalog(request.getPermissions());
        validateNameIsUnique(request.getName(), null);

        Role role = new Role();
        roleMapper.updateEntity(request, role);

        return toResponse(roleRepository.save(role));
    }

    @Transactional
    public RoleResponseDTO updateRole(String uuid, RoleRequestDTO request) {
        Role role = findRoleByUuid(uuid);

        validateRoleIsEditable(role);

        request.setName(request.getName().strip());

        validateNameIsNotReserved(request.getName());
        validatePermissionsAreInCatalog(request.getPermissions());
        validateNameIsUnique(request.getName(), uuid);

        roleMapper.updateEntity(request, role);

        return toResponse(role);
    }

    @Transactional
    public void deleteRole(String uuid) {
        Role role = findRoleByUuid(uuid);

        validateRoleIsEditable(role);

        if (userRepository.existsByRolesUuidAndDeletedOnIsNull(uuid)) {
            throw new RoleInUseException(role.getName());
        }

        roleRepository.delete(role);
    }

    private static void validateRoleIsEditable(Role role) {
        if (role.isSystem()) {
            throw new SystemRoleNotEditableException(role.getName());
        }
    }

    private RoleResponseDTO toResponse(Role role) {
        RoleResponseDTO responseDTO = roleMapper.toResponse(role);

        if (role.isSystem()) {
            responseDTO.setPermissions(permissionService.getSystemRolePermissions(role.getCode()));
        }

        return responseDTO;
    }

    private void validateNameIsNotReserved(String name) {
        if (name.toUpperCase(Locale.ROOT).startsWith(SecurityConstants.SYSTEM_ROLE_NAME_PREFIX.toUpperCase(Locale.ROOT))) {
            throw new ReservedRoleNameException(name);
        }
    }

    private void validatePermissionsAreInCatalog(Set<String> permissions) {
        Set<String> unknown = new LinkedHashSet<>(permissions);
        unknown.removeAll(permissionService.getAvailablePermissions());

        if (!unknown.isEmpty()) {
            throw new UnknownPermissionException(unknown);
        }
    }

    private void validateNameIsUnique(String name, @Nullable String excludedUuid) {
        roleRepository.findByNameIgnoreCase(name)
                .filter(existing -> !existing.getUuid().equals(excludedUuid))
                .ifPresent(existing -> {
                    throw new RoleAlreadyExistsException(name);
                });
    }

    private Role findRoleByUuid(String uuid) {
        return roleRepository.findByUuid(uuid)
                .orElseThrow(() -> new RoleNotFoundException(uuid));
    }

}
