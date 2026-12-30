package com.marcoaga02.modularhub.modules.taskdule;

import com.marcoaga02.modularhub.core.ModulePlugin;
import com.marcoaga02.modularhub.core.RoleText;
import com.marcoaga02.modularhub.core.domain.model.Language;
import com.marcoaga02.modularhub.modules.taskdule.util.constant.TaskdulePermissions;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
public class TaskdulePlugin implements ModulePlugin {

    @Override
    public String getNamespace() {
        return TaskdulePermissions.NAMESPACE;
    }

    @Override
    public String getPath() {
        return "taskdule";
    }

    @Override
    public String getName() {
        return "modules.taskdule.name";
    }

    @Override
    public String getIcon() {
        return "pi pi-objects-column";
    }

    @Override
    public List<String> getPermissions() {
        return TaskdulePermissions.ALL;
    }

    @Override
    public Map<Language, RoleText> getSystemRoleTexts() {
        return Map.of(
                Language.IT, new RoleText("Gestore progetti",
                        "Crea progetti, entra in tutti come amministratore e configura ruoli di progetto e workflow di default"),
                Language.EN, new RoleText("Project manager",
                        "Creates projects, joins all of them as an admin and configures project roles and default workflow"));
    }
}
