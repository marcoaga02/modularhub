package com.marcoaga02.modularhub.fixture;

import com.marcoaga02.modularhub.core.domain.model.User;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.Project;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.ProjectMember;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.ProjectPermission;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.ProjectRole;
import com.marcoaga02.modularhub.modules.taskdule.util.constant.ProjectRoleConstants;

import java.util.HashSet;
import java.util.Set;

import static com.marcoaga02.modularhub.fixture.UserFixtures.translations;

public final class ProjectFixtures {

    private ProjectFixtures() {
    }

    public static Project project(String code) {
        Project project = new Project();
        project.setName("name-" + code);
        project.setDescription("description-" + code);
        project.setCode(code);
        return project;
    }

    public static ProjectRole projectAdminRole() {
        ProjectRole role = projectRole("project-admin");
        role.setCode(ProjectRoleConstants.ADMIN_CODE);
        return role;
    }

    public static ProjectRole projectSystemRole() {
        ProjectRole role = projectRole("project-auditor", ProjectPermission.TASK_READ);
        role.setCode("AUDITOR");
        return role;
    }

    public static ProjectRole projectRole(String name, ProjectPermission... permissions) {
        ProjectRole role = new ProjectRole();
        role.setTranslations(translations(name));
        role.setPermissions(new HashSet<>(Set.of(permissions)));
        return role;
    }

    public static ProjectMember member(Project project, User user, ProjectRole role) {
        ProjectMember member = new ProjectMember();
        member.setProject(project);
        member.setUser(user);
        member.setRole(role);
        return member;
    }
}
