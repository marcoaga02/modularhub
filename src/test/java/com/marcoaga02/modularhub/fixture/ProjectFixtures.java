package com.marcoaga02.modularhub.fixture;

import com.marcoaga02.modularhub.core.domain.model.User;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.Project;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.ProjectMember;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.ProjectRole;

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

    public static ProjectMember member(Project project, User user, ProjectRole role) {
        ProjectMember member = new ProjectMember();
        member.setProject(project);
        member.setUser(user);
        member.setRole(role);
        return member;
    }
}
