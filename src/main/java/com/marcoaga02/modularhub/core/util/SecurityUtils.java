package com.marcoaga02.modularhub.core.util;

import com.marcoaga02.modularhub.core.util.constant.SecurityConstants;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public final class SecurityUtils {

    private SecurityUtils() {
    }

    public static boolean hasPermission(String permission) {
        return hasAnyPermission(List.of(permission));
    }

    public static boolean hasAnyPermission(Collection<String> permissions) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null) {
            return false;
        }

        Set<String> expectedAuthorities = permissions.stream()
                .map(permission -> SecurityConstants.PERMISSION_PREFIX + permission)
                .collect(Collectors.toSet());

        return authentication.getAuthorities().stream()
                .anyMatch(authority -> expectedAuthorities.contains(authority.getAuthority()));
    }
}
