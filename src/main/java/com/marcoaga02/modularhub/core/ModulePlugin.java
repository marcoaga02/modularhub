package com.marcoaga02.modularhub.core;

public interface ModulePlugin extends PermissionProvider {

    String getPath();

    String getName();

    String getDescription();

    String getIcon();

}
