package com.marcoaga02.modularhub.core.domain.service;

import com.marcoaga02.modularhub.core.PermissionProvider;
import com.marcoaga02.modularhub.core.api.dto.PermissionGroupDTO;
import com.marcoaga02.modularhub.core.domain.repository.UserRepository;
import com.marcoaga02.modularhub.core.domain.repository.UserRolePermission;
import com.marcoaga02.modularhub.core.util.constant.SecurityConstants;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
public class PermissionService {

    private final List<PermissionProvider> providers;

    private final UserRepository userRepository;

    public PermissionService(List<PermissionProvider> providers, UserRepository userRepository) {
        this.providers = providers;
        this.userRepository = userRepository;
    }

    public Set<String> getAvailablePermissions() {
        return providers.stream()
                .flatMap(provider -> provider.getPermissions().stream())
                .collect(Collectors.collectingAndThen(Collectors.toCollection(TreeSet::new), Collections::unmodifiableSet));
    }

    public List<PermissionGroupDTO> getPermissionCatalog() {
        // TODO un PermissionGroupDTO per provider (namespace + permessi nell'ordine dichiarato), prima CORE poi i moduli
        throw new UnsupportedOperationException("TODO");
    }

    public Set<String> getEffectivePermissions(String identityId) {
        List<UserRolePermission> grants = userRepository.findActiveRolePermissionsByIdentityId(identityId);
        Set<String> available = getAvailablePermissions();

        if (grants.stream().anyMatch(grant -> SecurityConstants.ADMIN_ROLE_CODE.equals(grant.roleCode()))) {
            return available;
        }

        return grants.stream()
                .flatMap(grant -> grantedPermissions(grant, available))
                .collect(Collectors.collectingAndThen(Collectors.toCollection(TreeSet::new), Collections::unmodifiableSet));
    }

    private Stream<String> grantedPermissions(UserRolePermission grant, Set<String> available) {
        if (grant.isSystemRole()) {
            return permissionsOfNamespace(grant.roleCode());
        }

        return Stream.ofNullable(grant.permission()).filter(available::contains);
    }

    private Stream<String> permissionsOfNamespace(String namespace) {
        return providers.stream()
                .filter(provider -> provider.getNamespace().equals(namespace))
                .flatMap(provider -> provider.getPermissions().stream());
    }
}
