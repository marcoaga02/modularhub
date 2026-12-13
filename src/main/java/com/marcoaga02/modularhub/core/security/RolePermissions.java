package com.marcoaga02.modularhub.core.security;

import com.marcoaga02.modularhub.core.util.SecurityUtils;
import com.marcoaga02.modularhub.core.util.constant.CorePermissions;
import org.springframework.stereotype.Component;

@Component("rolePermissions")
public class RolePermissions {

    public boolean canManageRoles() {
        return SecurityUtils.hasPermission(CorePermissions.ROLE_MANAGEMENT);
    }
}
