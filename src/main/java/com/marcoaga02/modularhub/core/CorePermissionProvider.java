package com.marcoaga02.modularhub.core;

import com.marcoaga02.modularhub.core.domain.model.Language;
import com.marcoaga02.modularhub.core.util.constant.CorePermissions;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
public class CorePermissionProvider implements PermissionProvider {

    @Override
    public String getNamespace() {
        return CorePermissions.NAMESPACE;
    }

    @Override
    public String getIcon() {
        return "pi pi-server";
    }

    @Override
    public List<String> getPermissions() {
        return List.of(
                CorePermissions.ROLE_MANAGEMENT
        );
    }

    @Override
    public Map<Language, RoleText> getSystemRoleTexts() {
        return Map.of(
                Language.IT, new RoleText("Gestore ruoli", "Crea e modifica i ruoli e i loro permessi"),
                Language.EN, new RoleText("Role manager", "Creates and edits roles and their permissions"));
    }
}
