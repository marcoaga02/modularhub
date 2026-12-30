package com.marcoaga02.modularhub.modules.usermanagement.util.constant;

import java.util.List;

public final class UserManagementPermissions {

    private UserManagementPermissions() {
        /* This utility class should not be instantiated */
    }

    public static final String NAMESPACE = "USER_MANAGEMENT";

    public static final String USER_READ = NAMESPACE + ":USER_READ";

    public static final String USER_CREATE = NAMESPACE + ":USER_CREATE";

    public static final String USER_UPDATE = NAMESPACE + ":USER_UPDATE";

    public static final String USER_DELETE = NAMESPACE + ":USER_DELETE";

    public static final String USER_ROLE_ASSIGNMENT = NAMESPACE + ":USER_ROLE_ASSIGNMENT";

    public static final String USER_PASSWORD_RESET = NAMESPACE + ":USER_PASSWORD_RESET";

    public static final List<String> ALL = List.of(
            USER_READ,
            USER_CREATE,
            USER_UPDATE,
            USER_DELETE,
            USER_ROLE_ASSIGNMENT,
            USER_PASSWORD_RESET
    );
}
