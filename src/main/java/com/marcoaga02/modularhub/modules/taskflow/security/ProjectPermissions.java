package com.marcoaga02.modularhub.modules.taskflow.security;

import com.marcoaga02.modularhub.core.util.SecurityUtils;
import com.marcoaga02.modularhub.modules.taskflow.util.constant.TaskFlowPermissions;
import org.springframework.stereotype.Component;

@Component("projectPermissions")
public class ProjectPermissions {

    public boolean canReadProjects() {
        return SecurityUtils.hasAnyPermission(
                TaskFlowPermissions.PROJECT_READ,
                TaskFlowPermissions.PROJECT_CREATE,
                TaskFlowPermissions.PROJECT_UPDATE,
                TaskFlowPermissions.PROJECT_DELETE
        );
    }

    public boolean canCreateProjects() {
        return SecurityUtils.hasPermission(TaskFlowPermissions.PROJECT_CREATE);
    }

    public boolean canUpdateProjects() {
        return SecurityUtils.hasPermission(TaskFlowPermissions.PROJECT_UPDATE);
    }

    public boolean canDeleteProjects() {
        return SecurityUtils.hasPermission(TaskFlowPermissions.PROJECT_DELETE);
    }

}
