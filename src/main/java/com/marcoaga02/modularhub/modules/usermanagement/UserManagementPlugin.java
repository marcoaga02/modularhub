package com.marcoaga02.modularhub.modules.usermanagement;

import com.marcoaga02.modularhub.core.ModulePlugin;
import com.marcoaga02.modularhub.core.RoleText;
import com.marcoaga02.modularhub.core.SampleRole;
import com.marcoaga02.modularhub.core.domain.model.Language;
import com.marcoaga02.modularhub.core.util.constant.CorePermissions;
import com.marcoaga02.modularhub.modules.usermanagement.util.constant.UserManagementPermissions;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Set;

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
                UserManagementPermissions.USER_READ,
                UserManagementPermissions.USER_CREATE,
                UserManagementPermissions.USER_UPDATE,
                UserManagementPermissions.USER_DELETE,
                UserManagementPermissions.USER_ROLE_ASSIGNMENT,
                UserManagementPermissions.USER_PASSWORD_RESET
        );
    }

    @Override
    public Map<Language, RoleText> getSystemRoleTexts() {
        return Map.of(
                Language.IT, new RoleText("Gestore utenti", "Gestisce gli utenti e assegna loro i ruoli"),
                Language.EN, new RoleText("User manager", "Manages users and assigns their roles"));
    }

    @Override
    public List<SampleRole> getSampleRoles() {
        return List.of(
                new SampleRole(
                        Map.of(
                                Language.IT, new RoleText("Visualizzatore utenti", "Consulta l'elenco e il dettaglio degli utenti"),
                                Language.EN, new RoleText("User viewer", "Views the list and details of users")),
                        Set.of(UserManagementPermissions.USER_READ)),
                new SampleRole(
                        Map.of(
                                Language.IT, new RoleText("Editor utenti", "Modifica gli utenti esistenti e ne reimposta la password, senza cambiarne i ruoli"),
                                Language.EN, new RoleText("User editor", "Edits existing users and resets their passwords, without changing their roles")),
                        Set.of(UserManagementPermissions.USER_UPDATE, UserManagementPermissions.USER_PASSWORD_RESET)),
                new SampleRole(
                        Map.of(
                                Language.IT, new RoleText("Gestore accessi utenti", "Crea gli utenti, definisce i ruoli e li assegna"),
                                Language.EN, new RoleText("User access manager", "Creates users, defines roles and assigns them")),
                        Set.of(UserManagementPermissions.USER_CREATE, UserManagementPermissions.USER_UPDATE,
                                UserManagementPermissions.USER_ROLE_ASSIGNMENT, CorePermissions.ROLE_MANAGEMENT))
        );
    }
}
