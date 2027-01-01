package com.marcoaga02.modularhub.modules.taskdule;

import com.marcoaga02.modularhub.core.ModulePlugin;
import com.marcoaga02.modularhub.core.RoleText;
import com.marcoaga02.modularhub.core.SampleRole;
import com.marcoaga02.modularhub.core.domain.model.Language;
import com.marcoaga02.modularhub.modules.taskdule.util.constant.TaskdulePermissions;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Set;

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

    @Override
    public List<SampleRole> getSampleRoles() {
        return List.of(
                new SampleRole(
                        Map.of(
                                Language.IT, new RoleText("Membro dei progetti", "Lavora nei progetti a cui è stato aggiunto"),
                                Language.EN, new RoleText("Project member", "Works in the projects they were added to")),
                        Set.of(TaskdulePermissions.PROJECT_READ)),
                new SampleRole(
                        Map.of(
                                Language.IT, new RoleText("Creatore di progetti", "Crea progetti e lavora in quelli a cui è stato aggiunto"),
                                Language.EN, new RoleText("Project creator", "Creates projects and works in those they were added to")),
                        Set.of(TaskdulePermissions.PROJECT_READ, TaskdulePermissions.PROJECT_CREATE)),
                new SampleRole(
                        Map.of(
                                Language.IT, new RoleText("Configuratore di progetti", "Crea progetti e configura ruoli di progetto e workflow di default"),
                                Language.EN, new RoleText("Project configurator", "Creates projects and configures project roles and default workflow")),
                        Set.of(TaskdulePermissions.PROJECT_READ, TaskdulePermissions.PROJECT_CREATE,
                                TaskdulePermissions.PROJECT_ROLE_MANAGE, TaskdulePermissions.DEFAULT_WORKFLOW_MANAGE))
        );
    }
}
