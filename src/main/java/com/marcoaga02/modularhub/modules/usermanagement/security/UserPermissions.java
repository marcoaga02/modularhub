package com.marcoaga02.modularhub.modules.usermanagement.security;

import com.marcoaga02.modularhub.core.util.SecurityUtils;
import com.marcoaga02.modularhub.modules.usermanagement.util.constant.UserManagementPermissions;
import org.springframework.stereotype.Component;

@Component("userPermissions")
public class UserPermissions {

    public boolean canManageUsers() {
        return SecurityUtils.hasPermission(UserManagementPermissions.USER_MANAGEMENT);
    }

}
