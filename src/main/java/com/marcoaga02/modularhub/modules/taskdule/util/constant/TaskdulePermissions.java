package com.marcoaga02.modularhub.modules.taskdule.util.constant;

import java.util.List;

public final class TaskdulePermissions {

    private TaskdulePermissions() {
        /* This utility class should not be instantiated */
    }

    public static final String NAMESPACE = "TASKDULE";

    public static final String PROJECT_READ = NAMESPACE + ":PROJECT_READ";

    public static final String PROJECT_CREATE = NAMESPACE + ":PROJECT_CREATE";

    public static final String PROJECT_JOIN_ALL = NAMESPACE + ":PROJECT_JOIN_ALL";

    public static final String PROJECT_ROLE_MANAGE = NAMESPACE + ":PROJECT_ROLE_MANAGE";

    public static final String DEFAULT_WORKFLOW_MANAGE = NAMESPACE + ":DEFAULT_WORKFLOW_MANAGE";

    public static final List<String> ALL = List.of(
            PROJECT_READ,
            PROJECT_CREATE,
            PROJECT_JOIN_ALL,
            PROJECT_ROLE_MANAGE,
            DEFAULT_WORKFLOW_MANAGE
    );
}
