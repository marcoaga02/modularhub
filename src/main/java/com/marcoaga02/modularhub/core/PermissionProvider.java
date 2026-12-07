package com.marcoaga02.modularhub.core;

import java.util.List;

public interface PermissionProvider {

    String getNamespace();

    List<String> getPermissions();

}
