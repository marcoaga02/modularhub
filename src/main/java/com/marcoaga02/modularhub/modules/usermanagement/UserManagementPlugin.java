package com.marcoaga02.modularhub.modules.usermanagement;

import com.marcoaga02.modularhub.core.ModulePlugin;
import com.marcoaga02.modularhub.core.RoleText;
import com.marcoaga02.modularhub.core.domain.model.Language;
import com.marcoaga02.modularhub.modules.usermanagement.util.constant.UserManagementPermissions;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
public class UserManagementPlugin implements ModulePlugin {

    @Override
    public String getNamespace() {
        return UserManagementPermissions.NAMESPACE;
    }

    @Override
    public String getPath() {
        return "user-management";
    }

    @Override
    public String getName() {
        return "user-management";
    }

    @Override
    public String getDescription() {
        return "modules.user-management.description";
    }

    @Override
    public String getIcon() {
        return "pi pi-user";
    }

    @Override
    public List<String> getPermissions() {
        return List.of(
                UserManagementPermissions.USER_MANAGEMENT
        );
    }

    @Override
    public Map<Language, RoleText> getSystemRoleTexts() {
        return Map.of(
                Language.IT, new RoleText("Gestore utenti", "Gestisce gli utenti e assegna loro i ruoli"),
                Language.EN, new RoleText("User manager", "Manages users and assigns their roles"));
    }
}
