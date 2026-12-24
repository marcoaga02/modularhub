package com.marcoaga02.modularhub.modules.taskdule.security;

import com.marcoaga02.modularhub.core.util.SecurityUtils;
import com.marcoaga02.modularhub.modules.taskdule.util.constant.TaskdulePermissions;
import org.springframework.stereotype.Component;

@Component("taskPermissions")
public class TaskPermissions {

    public boolean canReadTasks() {
        return SecurityUtils.hasAnyPermission(TaskdulePermissions.ALL);
    }

    public boolean canCreateTasks() {
        return SecurityUtils.hasPermission(TaskdulePermissions.TASK_CREATE);
    }

}
