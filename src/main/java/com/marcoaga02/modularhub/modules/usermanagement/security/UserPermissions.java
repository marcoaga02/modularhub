package com.marcoaga02.modularhub.modules.usermanagement.security;

import com.marcoaga02.modularhub.core.util.SecurityUtils;
import com.marcoaga02.modularhub.modules.usermanagement.util.constant.UserManagementPermissions;
import org.springframework.stereotype.Component;

@Component("userPermissions")
public class UserPermissions {

    public boolean canReadUsers() {
        return SecurityUtils.hasAnyPermission(
                UserManagementPermissions.USER_READ,
                UserManagementPermissions.USER_CREATE,
                UserManagementPermissions.USER_UPDATE,
                UserManagementPermissions.USER_DELETE,
                UserManagementPermissions.USER_ROLE_ASSIGNMENT,
                UserManagementPermissions.USER_PASSWORD_RESET
        );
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
