package com.marcoaga02.modularhub.modules.taskdule.security;

import com.marcoaga02.modularhub.core.util.SecurityUtils;
import com.marcoaga02.modularhub.modules.taskdule.util.constant.TaskdulePermissions;
import org.springframework.stereotype.Component;

@Component("projectRolePermissions")
public class ProjectRolePermissions {

    public boolean canReadProjectRoles() {
        return SecurityUtils.hasAnyPermission(TaskdulePermissions.ALL);
    }

    public boolean canManageProjectRoles() {
        return SecurityUtils.hasPermission(TaskdulePermissions.PROJECT_ROLE_MANAGE);
    }

}
