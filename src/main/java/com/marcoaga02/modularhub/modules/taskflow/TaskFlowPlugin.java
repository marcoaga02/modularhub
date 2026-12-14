package com.marcoaga02.modularhub.modules.taskflow;

import com.marcoaga02.modularhub.core.ModulePlugin;
import com.marcoaga02.modularhub.core.RoleText;
import com.marcoaga02.modularhub.core.domain.model.Language;
import com.marcoaga02.modularhub.modules.taskflow.util.constant.TaskFlowPermissions;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
public class TaskFlowPlugin implements ModulePlugin {

    @Override
    public String getNamespace() {
        return TaskFlowPermissions.NAMESPACE;
    }

    @Override
    public String getPath() {
        return "taskflow";
    }

    @Override
    public String getName() {
        return "taskflow";
    }

    @Override
    public String getDescription() {
        return "modules.taskflow.description";
    }

    @Override
    public String getIcon() {
        return "pi pi-objects-column";
    }

    @Override
    public List<String> getPermissions() {
        return List.of(
                TaskFlowPermissions.PROJECT_READ,
                TaskFlowPermissions.PROJECT_CREATE,
                TaskFlowPermissions.PROJECT_UPDATE,
                TaskFlowPermissions.PROJECT_DELETE
        );
    }

    @Override
    public Map<Language, RoleText> getSystemRoleTexts() {
        return Map.of(
                Language.IT, new RoleText("Gestore TaskFlow", "Gestisce i progetti di TaskFlow"),
                Language.EN, new RoleText("TaskFlow manager", "Manages the TaskFlow projects"));
    }
}
