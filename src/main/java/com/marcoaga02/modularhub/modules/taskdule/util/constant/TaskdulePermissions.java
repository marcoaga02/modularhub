package com.marcoaga02.modularhub.modules.taskdule.util.constant;

import java.util.List;

public final class TaskdulePermissions {

    private TaskdulePermissions() {
        /* This utility class should not be instantiated */
    }

    public static final String NAMESPACE = "TASKDULE";

    public static final String PROJECT_READ = "PROJECT_READ";

    public static final String PROJECT_CREATE = "PROJECT_CREATE";

    public static final String PROJECT_UPDATE = "PROJECT_UPDATE";

    public static final String PROJECT_DELETE = "PROJECT_DELETE";

    public static final String PROJECT_WORKFLOW_MANAGE = "PROJECT_WORKFLOW_MANAGE";

    public static final String DEFAULT_WORKFLOW_MANAGE = "DEFAULT_WORKFLOW_MANAGE";

    public static final String TASK_CREATE = "TASK_CREATE";

    public static final List<String> ALL = List.of(
            PROJECT_READ,
            PROJECT_CREATE,
            PROJECT_UPDATE,
            PROJECT_DELETE,
            PROJECT_WORKFLOW_MANAGE,
            DEFAULT_WORKFLOW_MANAGE,
            TASK_CREATE
    );
}
