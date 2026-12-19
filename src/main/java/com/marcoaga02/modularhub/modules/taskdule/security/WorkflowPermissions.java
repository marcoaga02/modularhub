package com.marcoaga02.modularhub.modules.taskdule.security;

import com.marcoaga02.modularhub.core.util.SecurityUtils;
import com.marcoaga02.modularhub.modules.taskdule.util.constant.TaskdulePermissions;
import org.springframework.stereotype.Component;

@Component("workflowPermissions")
public class WorkflowPermissions {

    public boolean canReadWorkflow() {
        return SecurityUtils.hasAnyPermission(TaskdulePermissions.ALL);
    }

    public boolean canManageWorkflow() {
        return SecurityUtils.hasPermission(TaskdulePermissions.PROJECT_WORKFLOW_MANAGE);
    }

}
