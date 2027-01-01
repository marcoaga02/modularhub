package com.marcoaga02.modularhub.modules.taskdule.api.controller;

import com.marcoaga02.modularhub.config.BaseApiIT;
import com.marcoaga02.modularhub.core.domain.model.Language;
import com.marcoaga02.modularhub.core.domain.model.Role;
import com.marcoaga02.modularhub.core.domain.model.User;
import com.marcoaga02.modularhub.core.domain.repository.RoleRepository;
import com.marcoaga02.modularhub.core.domain.repository.UserRepository;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.TaskduleExceptionCodes;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.Project;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.ProjectPermission;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.ProjectRole;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.Task;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.WorkflowState;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.ProjectMemberRepository;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.ProjectRepository;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.ProjectRoleRepository;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.TaskRepository;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.WorkflowStateRepository;
import com.marcoaga02.modularhub.modules.taskdule.util.constant.TaskdulePermissions;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static com.marcoaga02.modularhub.fixture.ProjectFixtures.member;
import static com.marcoaga02.modularhub.fixture.ProjectFixtures.project;
import static com.marcoaga02.modularhub.fixture.ProjectFixtures.projectRole;
import static com.marcoaga02.modularhub.fixture.TaskFixtures.assigned;
import static com.marcoaga02.modularhub.fixture.TaskFixtures.task;
import static com.marcoaga02.modularhub.fixture.UserFixtures.user;
import static com.marcoaga02.modularhub.fixture.WorkflowFixtures.state;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ProjectMemberApiIT extends BaseApiIT {

    private static final String PROJECT = "/taskdule/projects/{projectUuid}";
    private static final String MEMBERS = PROJECT + "/members";
    private static final String MEMBER = MEMBERS + "/{userUuid}";
    private static final String CANDIDATES = PROJECT + "/member-candidates";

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

    @Autowired
    private RoleRepository roleRepository;

    private Project alpha;

    private User anna;

    private User bruno;

    private User carla;

    private List<ProjectRole> defaultRoles;

    private ProjectRole admin;

    private ProjectRole memberRole;

    @BeforeEach
    void setUp() {
        alpha = projectRepository.save(project("ALPHA"));
        anna = saveUser("anna");
        bruno = saveUser("bruno");
        carla = saveUser("carla");
        defaultRoles = projectRoleRepository.findAll();
        admin = projectRoleRepository.findByCode("ADMIN").orElseThrow();
        memberRole = projectRoleRepository.findByTranslatedName(Language.EN, "Member").orElseThrow();
        projectMemberRepository.save(member(alpha, anna, admin));
        projectMemberRepository.save(member(alpha, bruno, memberRole));
    }

    @AfterEach
    void cleanUp() {
        taskRepository.deleteAll();
        workflowStateRepository.deleteAll();
        projectMemberRepository.deleteAll();
        projectRepository.deleteAll();
        userRepository.deleteAll();
        projectRoleRepository.deleteAll(projectRoleRepository.findAll().stream()
                .filter(role -> !defaultRoles.contains(role))
                .toList());
    }

    @Nested
    class GetProjectMembers {

        @Test
        void getProjectMembers_shouldReturnTheMembersOrderedByNameToAnyMember() throws Exception {
            mockMvc.perform(get(MEMBERS, alpha.getUuid()).with(as(bruno)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[*].userId", contains(anna.getUuid(), bruno.getUuid())))
                    .andExpect(jsonPath("$[*].username", contains("username-anna", "username-bruno")))
                    .andExpect(jsonPath("$[*].role.id", contains(admin.getUuid(), memberRole.getUuid())));
        }
    }

    @Nested
    class GetProjectMemberCandidates {

        @Test
        void getProjectMemberCandidates_shouldReturnTheUsersWithTaskduleAccessThatAreNotMembersOrderedByName() throws Exception {
            userRepository.save(user("dario", Language.IT));
            User aldo = saveUser("aldo");

            mockMvc.perform(get(CANDIDATES, alpha.getUuid()).with(as(anna)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[*].userId", contains(aldo.getUuid(), carla.getUuid())));
        }
    }

    @Nested
    class AddProjectMembers {

        @Test
        void addProjectMembers_shouldGiveEveryUserAccessToTheProject() throws Exception {
            User dario = saveUser("dario");

            mockMvc.perform(add(dario, carla).with(as(anna)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$[*].userId", contains(carla.getUuid(), dario.getUuid())))
                    .andExpect(jsonPath("$[*].role.id", contains(memberRole.getUuid(), memberRole.getUuid())));

            for (User added : List.of(carla, dario)) {
                mockMvc.perform(get(PROJECT, alpha.getUuid()).with(as(added)))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.role.id").value(memberRole.getUuid()));
            }
        }

        @Test
        void addProjectMembers_shouldReturnConflictAndAddNobody_whenOneUserIsAlreadyAMember() throws Exception {
            mockMvc.perform(add(carla, bruno).with(as(anna)))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.errorCode")
                            .value(TaskduleExceptionCodes.Model.ProjectMember.ALREADY_EXISTS));

            assertThat(roleOf(carla)).isNull();
        }

        @Test
        void addProjectMembers_shouldReturnBadRequestAndAddNobody_whenOneUserCannotAccessTaskdule() throws Exception {
            User dario = userRepository.save(user("dario", Language.IT));

            mockMvc.perform(add(carla, dario).with(as(anna)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errorCode").value(TaskduleExceptionCodes.Model.ProjectMember.NOT_ELIGIBLE));

            assertThat(roleOf(carla)).isNull();
            assertThat(roleOf(dario)).isNull();
        }

        @Test
        void addProjectMembers_shouldReturnForbiddenAndAddNobody_whenANonAdminAssignsTheAdminRole() throws Exception {
            User manager = saveMemberManager();

            assertAdminRequired(add(admin, carla).with(as(manager)));

            assertThat(roleOf(carla)).isNull();
        }

        @Test
        void addProjectMembers_shouldAddTheMember_whenANonAdminAssignsAnotherRole() throws Exception {
            User manager = saveMemberManager();

            mockMvc.perform(add(carla).with(as(manager)))
                    .andExpect(status().isCreated());

            assertThat(roleOf(carla)).isEqualTo(memberRole);
        }

        private MockHttpServletRequestBuilder add(User... users) {
            return add(memberRole, users);
        }

        private MockHttpServletRequestBuilder add(ProjectRole role, User... users) {
            String userIds = Stream.of(users).map(user -> "\"%s\"".formatted(user.getUuid()))
                    .collect(Collectors.joining(", "));
            return post(MEMBERS, alpha.getUuid()).contentType(MediaType.APPLICATION_JSON)
                    .content("{\"userIds\": [%s], \"roleId\": \"%s\"}".formatted(userIds, role.getUuid()));
        }
    }

    @Nested
    class UpdateProjectMember {

        @Test
        void updateProjectMember_shouldPersistTheNewRole() throws Exception {
            mockMvc.perform(changeRole(bruno, admin).with(as(anna)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.role.admin").value(true));

            assertThat(roleOf(bruno)).isEqualTo(admin);
        }

        @Test
        void updateProjectMember_shouldReturnForbiddenAndKeepTheRole_whenMemberIsTheLastAdmin() throws Exception {
            mockMvc.perform(changeRole(anna, memberRole).with(as(anna)))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.errorCode").value(TaskduleExceptionCodes.Model.ProjectMember.LAST_ADMIN));

            assertThat(roleOf(anna)).isEqualTo(admin);
        }
    }

    @Nested
    class ManageAdmins {

        private User manager;

        @BeforeEach
        void setUp() {
            manager = saveMemberManager();
            projectMemberRepository.save(member(alpha, carla, admin));
        }

        @Test
        void updateProjectMember_shouldReturnForbiddenAndKeepTheRole_whenANonAdminPromotesThemselves() throws Exception {
            ProjectRole managerRole = roleOf(manager);

            assertAdminRequired(changeRole(manager, admin).with(as(manager)));

            assertThat(roleOf(manager)).isEqualTo(managerRole);
        }

        @Test
        void updateProjectMember_shouldReturnForbiddenAndKeepTheRole_whenANonAdminDemotesAnAdmin() throws Exception {
            assertAdminRequired(changeRole(anna, memberRole).with(as(manager)));

            assertThat(roleOf(anna)).isEqualTo(admin);
        }

        @Test
        void removeProjectMember_shouldReturnForbiddenAndKeepTheMember_whenANonAdminRemovesAnAdmin() throws Exception {
            assertAdminRequired(delete(MEMBER, alpha.getUuid(), anna.getUuid()).with(as(manager)));

            assertThat(roleOf(anna)).isEqualTo(admin);
        }

        @Test
        void removeProjectMember_shouldRemoveTheMember_whenANonAdminRemovesANonAdmin() throws Exception {
            mockMvc.perform(delete(MEMBER, alpha.getUuid(), bruno.getUuid()).with(as(manager)))
                    .andExpect(status().isNoContent());

            assertThat(roleOf(bruno)).isNull();
        }
    }

    @Nested
    class JoinProject {

        private static final String JOIN = PROJECT + "/join";

        @Test
        void joinProject_shouldMakeTheUserAdmin_whenTheProjectHasNoActiveAdminLeft() throws Exception {
            anna.setEnabled(false);
            userRepository.save(anna);

            mockMvc.perform(post(JOIN, alpha.getUuid()).with(asJoiner(carla)))
                    .andExpect(status().isNoContent());

            assertThat(roleOf(carla)).isEqualTo(admin);
            mockMvc.perform(changeRole(bruno, admin).with(as(carla)))
                    .andExpect(status().isOk());
        }

        @Test
        void joinProject_shouldReturnConflictAndKeepTheRole_whenUserIsAlreadyAMember() throws Exception {
            mockMvc.perform(post(JOIN, alpha.getUuid()).with(asJoiner(bruno)))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.errorCode")
                            .value(TaskduleExceptionCodes.Model.ProjectMember.ALREADY_JOINED));

            assertThat(roleOf(bruno)).isEqualTo(memberRole);
        }

        private static RequestPostProcessor asJoiner(User user) {
            return jwtOf(user.getIdentityId(), TaskdulePermissions.PROJECT_JOIN_ALL);
        }
    }

    @Nested
    class RemoveProjectMember {

        @Test
        void removeProjectMember_shouldTakeAwayTheAccessToTheProject() throws Exception {
            mockMvc.perform(delete(MEMBER, alpha.getUuid(), bruno.getUuid()).with(as(anna)))
                    .andExpect(status().isNoContent());

            mockMvc.perform(get(PROJECT, alpha.getUuid()).with(as(bruno)))
                    .andExpect(status().isNotFound());
        }

        @Test
        void removeProjectMember_shouldKeepTheTasksOfTheMemberWithoutAssignee() throws Exception {
            WorkflowState todo = workflowStateRepository.save(state(alpha, "To Do", 0));
            taskRepository.saveAll(List.of(assigned(task(todo, 1, "001000"), bruno),
                    assigned(task(todo, 2, "002000"), anna)));

            mockMvc.perform(delete(MEMBER, alpha.getUuid(), bruno.getUuid()).with(as(anna)))
                    .andExpect(status().isNoContent());

            assertThat(taskRepository.findAll(Specification.unrestricted(), Sort.by("rank")))
                    .extracting(Task::getAssignee).containsExactly(null, anna);
        }

        @Test
        void removeProjectMember_shouldReturnForbidden_whenTheOtherAdminIsDisabled() throws Exception {
            User dario = user("dario", Language.IT);
            dario.setEnabled(false);
            userRepository.save(dario);
            projectMemberRepository.save(member(alpha, dario, admin));

            mockMvc.perform(delete(MEMBER, alpha.getUuid(), anna.getUuid()).with(as(anna)))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.errorCode").value(TaskduleExceptionCodes.Model.ProjectMember.LAST_ADMIN));

            assertThat(roleOf(anna)).isEqualTo(admin);
        }

        @Test
        void removeProjectMember_shouldKeepOneAdmin_whenTwoAdminsRemoveEachOtherAtTheSameTime() throws Exception {
            projectMemberRepository.save(member(alpha, carla, admin));
            List<Callable<Integer>> removals = List.of(() -> remove(anna, carla), () -> remove(carla, anna));

            try (ExecutorService executor = Executors.newFixedThreadPool(removals.size())) {
                List<Future<Integer>> results = executor.invokeAll(removals);

                assertThat(List.of(results.getFirst().get(), results.getLast().get()))
                        .containsExactlyInAnyOrder(204, 404);
            }
            assertThat(projectMemberRepository.countByRole(admin)).isEqualTo(1);
        }

        private int remove(User actor, User target) throws Exception {
            return mockMvc.perform(delete(MEMBER, alpha.getUuid(), target.getUuid()).with(as(actor)))
                    .andReturn().getResponse().getStatus();
        }
    }

    private void assertAdminRequired(MockHttpServletRequestBuilder request) throws Exception {
        mockMvc.perform(request)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value(TaskduleExceptionCodes.Model.Project.ADMIN_REQUIRED));
    }

    private MockHttpServletRequestBuilder changeRole(User user, ProjectRole role) {
        return put(MEMBER, alpha.getUuid(), user.getUuid()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"roleId\": \"%s\"}".formatted(role.getUuid()));
    }

    private ProjectRole roleOf(User user) {
        return projectMemberRepository.findRole(alpha, user.getIdentityId()).orElse(null);
    }

    private User saveMemberManager() {
        User user = saveUser("dario");
        ProjectRole role = projectRoleRepository.save(projectRole("manager", ProjectPermission.MEMBER_MANAGE));
        projectMemberRepository.save(member(alpha, user, role));
        return user;
    }

    private User saveUser(String key) {
        Role taskdule = roleRepository.findByCode(TaskdulePermissions.NAMESPACE).orElseThrow();
        User user = user(key, Language.IT);
        user.getRoles().add(taskdule);
        return userRepository.save(user);
    }

    private static RequestPostProcessor as(User user) {
        return jwtOf(user.getIdentityId(), TaskdulePermissions.PROJECT_READ);
    }
}
