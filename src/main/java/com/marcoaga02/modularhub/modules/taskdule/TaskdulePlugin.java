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
        return "taskdule";
    }

    @Override
    public String getDescription() {
        return "modules.taskdule.description";
    }

    @Override
    public String getIcon() {
        return "pi pi-objects-column";
    }

    @Override
    public List<String> getPermissions() {
        return List.of(
                TaskdulePermissions.PROJECT_READ,
                TaskdulePermissions.PROJECT_CREATE,
                TaskdulePermissions.PROJECT_UPDATE,
                TaskdulePermissions.PROJECT_DELETE
        );
    }

    @Override
    public Map<Language, RoleText> getSystemRoleTexts() {
        return Map.of(
                Language.IT, new RoleText("Gestore Taskdule", "Gestisce i progetti di Taskdule"),
                Language.EN, new RoleText("Taskdule manager", "Manages the Taskdule projects"));
    }
}
