package com.marcoaga02.modularhub.core.domain.service;

import com.marcoaga02.modularhub.core.api.dto.RoleCreateRequestDTO;
import com.marcoaga02.modularhub.core.api.dto.RoleResponseDTO;
import com.marcoaga02.modularhub.core.api.dto.RoleSummaryDTO;
import com.marcoaga02.modularhub.core.api.dto.RoleTranslationDTO;
import com.marcoaga02.modularhub.core.api.dto.RoleUpdateRequestDTO;
import com.marcoaga02.modularhub.core.api.exception.role.InvalidRoleTranslationsException;
import com.marcoaga02.modularhub.core.api.exception.role.RoleAlreadyExistsException;
import com.marcoaga02.modularhub.core.api.exception.role.RoleInUseException;
import com.marcoaga02.modularhub.core.api.exception.role.RoleNotFoundException;
import com.marcoaga02.modularhub.core.api.exception.role.RolePermissionOutsideNamespaceException;
import com.marcoaga02.modularhub.core.api.exception.role.SystemRoleNotEditableException;
import com.marcoaga02.modularhub.core.api.exception.role.UnknownPermissionException;
import com.marcoaga02.modularhub.core.api.exception.role.UnknownRoleNamespaceException;
import com.marcoaga02.modularhub.core.api.mapper.RoleMapper;
import com.marcoaga02.modularhub.core.domain.model.Language;
import com.marcoaga02.modularhub.core.domain.model.Role;
import com.marcoaga02.modularhub.core.domain.repository.RoleRepository;
import com.marcoaga02.modularhub.core.domain.repository.RoleUserCount;
import com.marcoaga02.modularhub.core.domain.repository.UserRepository;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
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
        return roleRepository.findAll(CREATION_ORDER).stream()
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

        normalizeTexts(request.getTranslations());

        validateTranslationsCoverEveryLanguage(request.getTranslations());
        validatePermissionsAreInCatalog(request.getPermissions());
        validatePermissionsAreInNamespace(request.getNamespace(), request.getPermissions());
        validateNamesAreUnique(request.getTranslations(), null);

        Role role = new Role();
        roleMapper.updateEntity(request, role);

        return toResponse(roleRepository.save(role), 0L);
    }

    @Transactional
    public RoleResponseDTO updateRole(String uuid, RoleUpdateRequestDTO request) {
        Role role = findRoleByUuid(uuid);

        validateRoleIsEditable(role);

        normalizeTexts(request.getTranslations());

        validateTranslationsCoverEveryLanguage(request.getTranslations());
        validatePermissionsAreInCatalog(request.getPermissions());
        validatePermissionsAreInNamespace(role.getNamespace(), request.getPermissions());
        validateNamesAreUnique(request.getTranslations(), uuid);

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

    private static void normalizeTexts(List<RoleTranslationDTO> translations) {
        translations.forEach(translation -> {
            translation.setName(translation.getName().strip());

            String description = translation.getDescription();
            translation.setDescription(description == null || description.isBlank() ? null : description.strip());
        });
    }

    private static void validateTranslationsCoverEveryLanguage(List<RoleTranslationDTO> translations) {
        List<Language> languages = translations.stream()
                .map(RoleService::languageOf)
                .toList();

        Set<Language> duplicated = languages.stream()
                .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()))
                .entrySet().stream()
                .filter(entry -> entry.getValue() > 1)
                .map(Map.Entry::getKey)
                .collect(Collectors.toCollection(() -> EnumSet.noneOf(Language.class)));

        if (!duplicated.isEmpty()) {
            throw InvalidRoleTranslationsException.duplicated(duplicated);
        }

        Set<Language> missing = EnumSet.allOf(Language.class);
        languages.forEach(missing::remove);

        if (!missing.isEmpty()) {
            throw InvalidRoleTranslationsException.missing(missing);
        }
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

    private void validateNamesAreUnique(List<RoleTranslationDTO> translations, @Nullable String excludedUuid) {
        translations.forEach(translation -> {
            Language language = languageOf(translation);

            roleRepository.findByTranslatedName(language, translation.getName())
                    .filter(existing -> !existing.getUuid().equals(excludedUuid))
                    .ifPresent(existing -> {
                        throw new RoleAlreadyExistsException(translation.getName(), language);
                    });
        });
    }

    private static Language languageOf(RoleTranslationDTO translation) {
        return Language.valueOf(translation.getLanguage().name());
    }

    private Role findRoleByUuid(String uuid) {
        return roleRepository.findByUuid(uuid)
                .orElseThrow(() -> new RoleNotFoundException(uuid));
    }

}
