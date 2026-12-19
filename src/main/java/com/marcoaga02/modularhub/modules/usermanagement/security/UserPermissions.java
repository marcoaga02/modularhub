package com.marcoaga02.modularhub.modules.usermanagement.security;

import com.marcoaga02.modularhub.core.util.SecurityUtils;
import com.marcoaga02.modularhub.modules.usermanagement.util.constant.UserManagementPermissions;
import org.springframework.stereotype.Component;

@Component("userPermissions")
public class UserPermissions {

    public boolean canReadUsers() {
        return SecurityUtils.hasAnyPermission(UserManagementPermissions.ALL);
    }

    public boolean canCreateUsers() {
        return SecurityUtils.hasPermission(UserManagementPermissions.USER_CREATE);
    }

    public boolean canUpdateUsers() {
        return SecurityUtils.hasPermission(UserManagementPermissions.USER_UPDATE);
    }

    public boolean canDeleteUsers() {
        return SecurityUtils.hasPermission(UserManagementPermissions.USER_DELETE);
    }

    public boolean canAssignRoles() {
        return SecurityUtils.hasPermission(UserManagementPermissions.USER_ROLE_ASSIGNMENT);
    }

    public boolean canResetPasswords() {
        return SecurityUtils.hasPermission(UserManagementPermissions.USER_PASSWORD_RESET);
    }

}
