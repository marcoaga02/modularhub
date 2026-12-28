package com.marcoaga02.modularhub.modules.taskdule.util.constant;

import java.util.List;

public final class TaskdulePermissions {

    private TaskdulePermissions() {
        /* This utility class should not be instantiated */
    }

    public static final String NAMESPACE = "TASKDULE";

    public static final String PROJECT_READ = "PROJECT_READ";

    public static final String PROJECT_CREATE = "PROJECT_CREATE";

    public static final String PROJECT_MANAGE_ALL = "PROJECT_MANAGE_ALL";

    public static final String DEFAULT_WORKFLOW_MANAGE = "DEFAULT_WORKFLOW_MANAGE";

    public static final List<String> ALL = List.of(
            PROJECT_READ,
            PROJECT_CREATE,
            PROJECT_MANAGE_ALL,
            DEFAULT_WORKFLOW_MANAGE
    );
}
