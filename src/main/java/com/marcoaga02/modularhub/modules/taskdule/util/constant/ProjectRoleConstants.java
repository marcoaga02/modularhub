package com.marcoaga02.modularhub.modules.taskdule.util.constant;

import com.marcoaga02.modularhub.core.RoleText;
import com.marcoaga02.modularhub.core.domain.model.Language;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.ProjectPermission;

import java.util.Map;
import java.util.Set;

public final class ProjectRoleConstants {

    private ProjectRoleConstants() {
        /* This utility class should not be instantiated */
    }

    public static final String ADMIN_CODE = "ADMIN";

    public static final Map<Language, RoleText> ADMIN_TEXTS = Map.of(
            Language.IT, new RoleText("Amministratore", "Ha tutti i permessi ed è l'unico a poter eliminare il progetto"),
            Language.EN, new RoleText("Administrator", "Has every permission and is the only one who can delete the project"));

    public static final Map<Language, RoleText> COORDINATOR_TEXTS = Map.of(
            Language.IT, new RoleText("Coordinatore", "Gestisce task, membri e workflow del progetto"),
            Language.EN, new RoleText("Coordinator", "Manages the tasks, members and workflow of the project"));

    public static final Set<ProjectPermission> COORDINATOR_PERMISSIONS =
            Set.of(ProjectPermission.TASK_READ, ProjectPermission.TASK_CREATE, ProjectPermission.TASK_UPDATE,
                    ProjectPermission.TASK_DELETE, ProjectPermission.MEMBER_MANAGE, ProjectPermission.WORKFLOW_MANAGE);

    public static final Map<Language, RoleText> MEMBER_TEXTS = Map.of(
            Language.IT, new RoleText("Membro", "Crea e modifica i task del progetto"),
            Language.EN, new RoleText("Member", "Creates and edits the tasks of the project"));

    public static final Set<ProjectPermission> MEMBER_PERMISSIONS =
            Set.of(ProjectPermission.TASK_READ, ProjectPermission.TASK_CREATE, ProjectPermission.TASK_UPDATE);

    public static final Map<Language, RoleText> OBSERVER_TEXTS = Map.of(
            Language.IT, new RoleText("Osservatore", "Consulta il progetto senza modificarlo"),
            Language.EN, new RoleText("Observer", "Views the project without changing it"));

    public static final Set<ProjectPermission> OBSERVER_PERMISSIONS = Set.of(ProjectPermission.TASK_READ);
}
