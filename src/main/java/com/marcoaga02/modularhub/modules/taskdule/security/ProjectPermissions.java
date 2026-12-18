package com.marcoaga02.modularhub.modules.taskdule.security;

import com.marcoaga02.modularhub.core.util.SecurityUtils;
import com.marcoaga02.modularhub.modules.taskdule.util.constant.TaskdulePermissions;
import org.springframework.stereotype.Component;

@Component("projectPermissions")
public class ProjectPermissions {

    public boolean canReadProjects() {
        return SecurityUtils.hasAnyPermission(
                TaskdulePermissions.PROJECT_READ,
                TaskdulePermissions.PROJECT_CREATE,
                TaskdulePermissions.PROJECT_UPDATE,
                TaskdulePermissions.PROJECT_DELETE
        );
    }

    public boolean canCreateProjects() {
        return SecurityUtils.hasPermission(TaskdulePermissions.PROJECT_CREATE);
    }

    public boolean canUpdateProjects() {
        return SecurityUtils.hasPermission(TaskdulePermissions.PROJECT_UPDATE);
    }

    public boolean canDeleteProjects() {
        return SecurityUtils.hasPermission(TaskdulePermissions.PROJECT_DELETE);
    }

}
