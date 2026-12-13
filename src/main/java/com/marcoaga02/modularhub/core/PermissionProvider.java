package com.marcoaga02.modularhub.core;

import com.marcoaga02.modularhub.core.domain.model.Language;

import java.util.List;
import java.util.Map;

public interface PermissionProvider {

    String getNamespace();

    String getIcon();

    List<String> getPermissions();

    Map<Language, RoleText> getSystemRoleTexts();

    default List<SampleRole> getSampleRoles() {
        return List.of();
    }

}
