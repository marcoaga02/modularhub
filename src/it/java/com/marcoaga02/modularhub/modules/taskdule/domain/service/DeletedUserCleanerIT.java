package com.marcoaga02.modularhub.modules.taskdule.domain.service;

import com.marcoaga02.modularhub.config.BaseApiIT;
import com.marcoaga02.modularhub.core.domain.model.Language;
import com.marcoaga02.modularhub.core.domain.model.User;
import com.marcoaga02.modularhub.core.domain.repository.UserRepository;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.Project;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.ProjectMember;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.ProjectRole;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.Task;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.WorkflowState;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.ProjectMemberRepository;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.ProjectRepository;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.ProjectRoleRepository;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.TaskRepository;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.WorkflowStateRepository;
import com.marcoaga02.modularhub.modules.usermanagement.util.constant.UserManagementPermissions;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.test.web.servlet.ResultActions;

import java.util.List;

import static com.marcoaga02.modularhub.fixture.ProjectFixtures.member;
import static com.marcoaga02.modularhub.fixture.ProjectFixtures.project;
import static com.marcoaga02.modularhub.fixture.TaskFixtures.assigned;
import static com.marcoaga02.modularhub.fixture.TaskFixtures.task;
import static com.marcoaga02.modularhub.fixture.UserFixtures.user;
import static com.marcoaga02.modularhub.fixture.WorkflowFixtures.state;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class DeletedUserCleanerIT extends BaseApiIT {

    @Autowired
    private ProjectRepository projectRepository;

    @Autowired
    private ProjectMemberRepository projectMemberRepository;

    @Autowired
    private WorkflowStateRepository workflowStateRepository;

    @Autowired
    private TaskRepository taskRepository;

    @Autowired
    private ProjectRoleRepository projectRoleRepository;

    @Autowired
    private UserRepository userRepository;

    private Project alpha;

    private Project beta;

    private User mario;

    private User luisa;

    @BeforeEach
    void setUp() {
        mario = userRepository.save(user("mario", Language.IT));
        luisa = userRepository.save(user("luisa", Language.IT));
        alpha = projectRepository.save(project("ALPHA"));
        beta = projectRepository.save(project("BETA"));
        ProjectRole admin = projectRoleRepository.findByCode("ADMIN").orElseThrow();
        ProjectRole memberRole = projectRoleRepository.findByTranslatedName(Language.EN, "Member").orElseThrow();
        for (Project project : List.of(alpha, beta)) {
            WorkflowState todo = workflowStateRepository.save(state(project, "To Do", 0));
            projectMemberRepository.saveAll(List.of(member(project, mario, admin),
                    member(project, luisa, memberRole)));
            taskRepository.saveAll(List.of(assigned(task(todo, 1, "001000"), mario),
                    assigned(task(todo, 2, "002000"), luisa)));
        }
    }

    @AfterEach
    void cleanUp() {
        taskRepository.deleteAll();
        projectMemberRepository.deleteAll();
        workflowStateRepository.deleteAll();
        projectRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void deleteUser_shouldUnassignTheTasksAndDeleteTheMembershipsInEveryProject() throws Exception {
        deleteMario().andExpect(status().isNoContent());

        assertThat(assignees()).containsExactly(null, null, luisa, luisa);
        assertThat(membersOf(alpha)).containsExactly(luisa);
        assertThat(membersOf(beta)).containsExactly(luisa);
    }

    @Test
    void deleteUser_shouldKeepTheTasksAndTheMemberships_whenTheIdentityDeletionFails() throws Exception {
        doThrow(new IllegalStateException("identity error")).when(identityProvider).deleteUser(mario.getIdentityId());

        deleteMario().andExpect(status().isInternalServerError());

        assertThat(userRepository.findByUuidAndDeletedOnIsNull(mario.getUuid())).isPresent();
        assertThat(assignees()).containsExactly(mario, mario, luisa, luisa);
        assertThat(membersOf(alpha)).containsExactly(luisa, mario);
        assertThat(membersOf(beta)).containsExactly(luisa, mario);
    }

    private List<User> assignees() {
        return taskRepository.findAll(Specification.unrestricted(), Sort.by("rank")).stream()
                .map(Task::getAssignee)
                .toList();
    }

    private List<User> membersOf(Project project) {
        return projectMemberRepository.findMembers(project).stream().map(ProjectMember::getUser).toList();
    }

    private ResultActions deleteMario() throws Exception {
        return mockMvc.perform(delete("/user-management/users/{uuid}", mario.getUuid())
                .with(jwtOf("admin-identity-id", UserManagementPermissions.USER_DELETE)));
    }
}
