package com.marcoaga02.modularhub.modules.taskdule.security;

import com.marcoaga02.modularhub.core.util.SecurityUtils;
import com.marcoaga02.modularhub.modules.taskdule.util.constant.TaskdulePermissions;
import org.springframework.stereotype.Component;

@Component("defaultWorkflowPermissions")
public class DefaultWorkflowPermissions {

    public boolean canReadDefaultWorkflow() {
        return SecurityUtils.hasAnyPermission(TaskdulePermissions.ALL);
    }

    public boolean canManageDefaultWorkflow() {
        return SecurityUtils.hasPermission(TaskdulePermissions.DEFAULT_WORKFLOW_MANAGE);
    }

}
