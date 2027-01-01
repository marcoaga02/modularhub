package com.marcoaga02.modularhub.modules.taskdule.api.controller;

import com.marcoaga02.modularhub.config.BaseApiIT;
import com.marcoaga02.modularhub.core.domain.model.Language;
import com.marcoaga02.modularhub.core.domain.model.User;
import com.marcoaga02.modularhub.core.domain.repository.UserRepository;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.TaskduleExceptionCodes;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.Project;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.ProjectMember;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.ProjectPermission;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.ProjectRole;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.WorkflowState;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.ProjectMemberRepository;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.ProjectRepository;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.ProjectRoleRepository;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.TaskRepository;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.WorkflowStateRepository;
import com.marcoaga02.modularhub.modules.taskdule.util.constant.TaskdulePermissions;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Stream;

import static com.marcoaga02.modularhub.fixture.ProjectFixtures.member;
import static com.marcoaga02.modularhub.fixture.ProjectFixtures.project;
import static com.marcoaga02.modularhub.fixture.ProjectFixtures.projectRole;
import static com.marcoaga02.modularhub.fixture.UserFixtures.user;
import static com.marcoaga02.modularhub.fixture.WorkflowFixtures.state;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.params.provider.Arguments.arguments;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ProjectAccessApiIT extends BaseApiIT {

    private static final String PROJECTS = "/taskdule/projects";
    private static final String STATE_BODY = """
            {"name": "Review", "initialState": false, "finalState": false}
            """;

    @Autowired
    private ProjectRepository projectRepository;

    @Autowired
    private ProjectMemberRepository projectMemberRepository;

    @Autowired
    private ProjectRoleRepository projectRoleRepository;

    @Autowired
    private WorkflowStateRepository workflowStateRepository;

    @Autowired
    private TaskRepository taskRepository;

    @Autowired
    private UserRepository userRepository;

    private Project alpha;

    private User member;

    private User outsider;

    private List<ProjectRole> defaultRoles;

    private ProjectRole admin;

    private ProjectRole memberRole;

    @BeforeEach
    void setUp() {
        alpha = projectRepository.save(project("ALPHA"));
        WorkflowState todo = state(alpha, "To Do", 0);
        todo.setInitialState(true);
        workflowStateRepository.save(todo);
        Project beta = projectRepository.save(project("BETA"));
        member = userRepository.save(user("member", Language.IT));
        outsider = userRepository.save(user("outsider", Language.IT));
        defaultRoles = projectRoleRepository.findAll();
        admin = projectRoleRepository.findByCode("ADMIN").orElseThrow();
        memberRole = projectRoleRepository.findByTranslatedName(Language.EN, "Member").orElseThrow();
        projectMemberRepository.save(member(alpha, member, memberRole));
        projectMemberRepository.save(member(beta, outsider, admin));
    }

    @AfterEach
    void cleanUp() {
        projectMemberRepository.deleteAll();
        taskRepository.deleteAll();
        workflowStateRepository.deleteAll();
        projectRepository.deleteAll();
        userRepository.deleteAll();
        projectRoleRepository.deleteAll(projectRoleRepository.findAll().stream()
                .filter(role -> !defaultRoles.contains(role))
                .toList());
    }

    @Test
    void projects_shouldContainOnlyTheProjectsOfTheUserWithTheirRole() throws Exception {
        mockMvc.perform(get(PROJECTS).with(as(member)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].code", contains("ALPHA")))
                .andExpect(jsonPath("$[*].role.id", contains(memberRole.getUuid())))
                .andExpect(jsonPath("$[0].permissions", containsInAnyOrder("TASK_READ", "TASK_CREATE", "TASK_UPDATE")));
    }

    @Test
    void projects_shouldContainOnlyTheProjectsOfTheUser_whenUserCanJoinEveryProject() throws Exception {
        mockMvc.perform(get(PROJECTS).with(jwtOf(member.getIdentityId(), TaskdulePermissions.PROJECT_JOIN_ALL)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].code", contains("ALPHA")));
    }

    @Test
    void createProject_shouldMakeTheCreatorAdminOfTheProject() throws Exception {
        mockMvc.perform(post(PROJECTS).with(jwtOf(member.getIdentityId(), TaskdulePermissions.PROJECT_CREATE))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"Gamma\", \"code\": \"GAMMA\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role.admin").value(true));

        mockMvc.perform(get(PROJECTS).queryParam("text", "gamma").with(as(member)))
                .andExpect(jsonPath("$[*].role.id", contains(admin.getUuid())));
    }

    static Stream<Endpoint> memberEndpoints() {
        return Stream.of(
                new Endpoint(HttpMethod.GET, "", ""),
                new Endpoint(HttpMethod.GET, "/members", ""),
                new Endpoint(HttpMethod.GET, "/workflow", ""),
                new Endpoint(HttpMethod.GET, "/tasks", ""));
    }

    static Stream<Arguments> permissionEndpoints() {
        String task = "/tasks/task-uuid";

        return Stream.of(
                arguments(ProjectPermission.TASK_CREATE,
                        new Endpoint(HttpMethod.POST, "/tasks", "{\"name\": \"Login page\"}")),
                arguments(ProjectPermission.TASK_UPDATE,
                        new Endpoint(HttpMethod.PUT, task + "/name", "{\"name\": \"Login\"}")),
                arguments(ProjectPermission.TASK_UPDATE, new Endpoint(HttpMethod.PUT, task + "/description", "{}")),
                arguments(ProjectPermission.TASK_UPDATE,
                        new Endpoint(HttpMethod.PUT, task + "/priority", "{\"priority\": \"LOW\"}")),
                arguments(ProjectPermission.TASK_UPDATE,
                        new Endpoint(HttpMethod.PUT, task + "/state", "{\"stateId\": \"state-uuid\"}")),
                arguments(ProjectPermission.TASK_UPDATE, new Endpoint(HttpMethod.PUT, task + "/assignee", "{}")),
                arguments(ProjectPermission.TASK_UPDATE, new Endpoint(HttpMethod.PUT, task + "/position", "{}")),
                arguments(ProjectPermission.TASK_DELETE, new Endpoint(HttpMethod.DELETE, task, "")),
                arguments(ProjectPermission.PROJECT_UPDATE,
                        new Endpoint(HttpMethod.PUT, "", "{\"name\": \"Renamed\"}")),
                arguments(ProjectPermission.MEMBER_MANAGE, new Endpoint(HttpMethod.GET, "/member-candidates", "")),
                arguments(ProjectPermission.MEMBER_MANAGE, new Endpoint(HttpMethod.POST, "/members",
                        "{\"userIds\": [\"user-uuid\"], \"roleId\": \"role-uuid\"}")),
                arguments(ProjectPermission.MEMBER_MANAGE,
                        new Endpoint(HttpMethod.PUT, "/members/user-uuid", "{\"roleId\": \"role-uuid\"}")),
                arguments(ProjectPermission.MEMBER_MANAGE, new Endpoint(HttpMethod.DELETE, "/members/user-uuid", "")),
                arguments(ProjectPermission.WORKFLOW_MANAGE,
                        new Endpoint(HttpMethod.POST, "/workflow/states", STATE_BODY)),
                arguments(ProjectPermission.WORKFLOW_MANAGE,
                        new Endpoint(HttpMethod.PUT, "/workflow/states/state-uuid", STATE_BODY)),
                arguments(ProjectPermission.WORKFLOW_MANAGE,
                        new Endpoint(HttpMethod.DELETE, "/workflow/states/state-uuid", "")),
                arguments(ProjectPermission.WORKFLOW_MANAGE,
                        new Endpoint(HttpMethod.PUT, "/workflow/states/order", "{\"stateIds\": []}")),
                arguments(ProjectPermission.WORKFLOW_MANAGE,
                        new Endpoint(HttpMethod.PUT, "/workflow/transitions", "{\"transitions\": []}")));
    }

    static Stream<Endpoint> projectEndpoints() {
        return Stream.of(
                        memberEndpoints(),
                        permissionEndpoints().map(arguments -> (Endpoint) arguments.get()[1]),
                        Stream.of(new Endpoint(HttpMethod.DELETE, "", "")))
                .flatMap(Function.identity());
    }

    @ParameterizedTest
    @MethodSource("memberEndpoints")
    void memberEndpoints_shouldSucceed_whenTheRoleHasOnlyTheReadPermission(Endpoint endpoint) throws Exception {
        giveRoleWith(Set.of(ProjectPermission.TASK_READ));

        mockMvc.perform(endpoint.on(alpha).with(as(member)))
                .andExpect(status().is2xxSuccessful());
    }

    @ParameterizedTest
    @MethodSource("permissionEndpoints")
    void permissionEndpoints_shouldPassTheAccessCheck_whenTheRoleHasOnlyThePermission(
            ProjectPermission permission, Endpoint endpoint) throws Exception {
        giveRoleWith(Set.of(permission));

        mockMvc.perform(endpoint.on(alpha).with(as(member)))
                .andExpect(status().is(not(HttpStatus.FORBIDDEN.value())));
    }

    @ParameterizedTest
    @MethodSource("permissionEndpoints")
    void permissionEndpoints_shouldReturnForbidden_whenTheRoleHasEveryOtherPermission(
            ProjectPermission permission, Endpoint endpoint) throws Exception {
        giveRoleWith(EnumSet.complementOf(EnumSet.of(permission)));

        mockMvc.perform(endpoint.on(alpha).with(as(member)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value(TaskduleExceptionCodes.Model.Project.PERMISSION_REQUIRED));
    }

    @ParameterizedTest
    @MethodSource("permissionEndpoints")
    void permissionEndpoints_shouldReturnForbidden_whenTheRoleHasOnlyTheReadPermission(
            ProjectPermission permission, Endpoint endpoint) throws Exception {
        giveRoleWith(Set.of(ProjectPermission.TASK_READ));

        mockMvc.perform(endpoint.on(alpha).with(as(member)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value(TaskduleExceptionCodes.Model.Project.PERMISSION_REQUIRED));
    }

    @Test
    void deleteProject_shouldReturnForbidden_whenTheRoleHasEveryPermissionButIsNotAdmin() throws Exception {
        giveRoleWith(EnumSet.allOf(ProjectPermission.class));

        mockMvc.perform(new Endpoint(HttpMethod.DELETE, "", "").on(alpha).with(as(member)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value(TaskduleExceptionCodes.Model.Project.ADMIN_REQUIRED));
    }

    @ParameterizedTest
    @MethodSource("projectEndpoints")
    void projectEndpoints_shouldReturnNotFound_whenUserIsNotAMember(Endpoint endpoint) throws Exception {
        mockMvc.perform(endpoint.on(alpha).with(as(outsider)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errorCode").value(TaskduleExceptionCodes.Model.Project.NOT_FOUND));
    }

    private void giveRoleWith(Set<ProjectPermission> permissions) {
        ProjectRole role = projectRoleRepository
                .save(projectRole("custom", permissions.toArray(ProjectPermission[]::new)));
        ProjectMember membership = projectMemberRepository.findByProjectAndUserUuid(alpha, member.getUuid())
                .orElseThrow();
        membership.setRole(role);
        projectMemberRepository.save(membership);
    }

    private static RequestPostProcessor as(User user) {
        return jwtOf(user.getIdentityId(), TaskdulePermissions.PROJECT_READ);
    }

    record Endpoint(HttpMethod method, String path, String body) {

        MockHttpServletRequestBuilder on(Project project) {
            return request(method, PROJECTS + "/" + project.getUuid() + path)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(body);
        }
    }
}
