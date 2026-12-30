package com.marcoaga02.modularhub.core.domain.service;

import com.marcoaga02.modularhub.core.PermissionProvider;
import com.marcoaga02.modularhub.core.api.dto.PermissionGroupDTO;
import com.marcoaga02.modularhub.core.domain.repository.UserRepository;
import com.marcoaga02.modularhub.core.domain.repository.UserRolePermission;
import com.marcoaga02.modularhub.core.util.constant.CorePermissions;
import com.marcoaga02.modularhub.core.util.constant.SecurityConstants;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
public class PermissionService {

    private static final Comparator<PermissionProvider> CORE_FIRST_THEN_NAMESPACE = Comparator
            .comparing((PermissionProvider provider) -> CorePermissions.NAMESPACE.equals(provider.getNamespace()), Comparator.reverseOrder())
            .thenComparing(PermissionProvider::getNamespace);

    private final List<PermissionProvider> providers;

    private final UserRepository userRepository;

    public PermissionService(List<PermissionProvider> providers, UserRepository userRepository) {
        checkNamespaces(providers);
        checkPermissionPrefixes(providers);

        this.providers = providers;
        this.userRepository = userRepository;
    }

    public Set<String> getAvailablePermissions() {
        return providers.stream()
                .flatMap(provider -> provider.getPermissions().stream())
                .collect(Collectors.collectingAndThen(Collectors.toCollection(TreeSet::new), Collections::unmodifiableSet));
    }

    public List<PermissionGroupDTO> getPermissionCatalog() {
        return providers.stream()
                .sorted(CORE_FIRST_THEN_NAMESPACE)
                .map(provider -> new PermissionGroupDTO()
                        .namespace(provider.getNamespace())
                        .icon(provider.getIcon())
                        .permissions(provider.getPermissions()))
                .toList();
    }

    public boolean hasNamespace(String namespace) {
        return providers.stream().anyMatch(provider -> provider.getNamespace().equals(namespace));
    }

    public Set<String> getNamespacePermissions(String namespace) {
        return permissionsOfNamespace(namespace)
                .collect(Collectors.collectingAndThen(Collectors.toCollection(LinkedHashSet::new), Collections::unmodifiableSet));
    }

    public Set<String> getSystemRolePermissions(String roleCode) {
        if (SecurityConstants.ADMIN_ROLE_CODE.equals(roleCode)) {
            return getAvailablePermissions();
        }

        return getNamespacePermissions(roleCode);
    }

    public Set<String> getEffectivePermissions(String identityId) {
        List<UserRolePermission> grants = userRepository.findActiveRolePermissionsByIdentityId(identityId);
        Set<String> available = getAvailablePermissions();

        return grants.stream()
                .flatMap(grant -> grantedPermissions(grant, available))
                .collect(Collectors.collectingAndThen(Collectors.toCollection(TreeSet::new), Collections::unmodifiableSet));
    }

    private static void checkNamespaces(List<PermissionProvider> providers) {
        Set<String> namespaces = new HashSet<>();

        for (PermissionProvider provider : providers) {
            if (!namespaces.add(provider.getNamespace())) {
                throw new IllegalStateException("Permission namespace '%s' is declared by more than one provider"
                        .formatted(provider.getNamespace()));
            }
        }
    }

    private static void checkPermissionPrefixes(List<PermissionProvider> providers) {
        for (PermissionProvider provider : providers) {
            String prefix = provider.getNamespace() + ":";

            for (String permission : provider.getPermissions()) {
                if (!permission.startsWith(prefix)) {
                    throw new IllegalStateException("Permission '%s' must start with '%s'".formatted(permission, prefix));
                }
            }
        }
    }

    private Stream<String> grantedPermissions(UserRolePermission grant, Set<String> available) {
        if (grant.isSystemRole()) {
            return getSystemRolePermissions(grant.roleCode()).stream();
        }

        return Stream.ofNullable(grant.permission()).filter(available::contains);
    }

    private Stream<String> permissionsOfNamespace(String namespace) {
        return providers.stream()
                .filter(provider -> provider.getNamespace().equals(namespace))
                .flatMap(provider -> provider.getPermissions().stream());
    }
}
