package com.marcoaga02.modularhub.fixture;

import com.marcoaga02.modularhub.modules.taskflow.domain.model.Project;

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
}
