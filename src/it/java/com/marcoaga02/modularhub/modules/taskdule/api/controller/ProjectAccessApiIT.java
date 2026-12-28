package com.marcoaga02.modularhub.modules.taskdule.api.controller;

import com.marcoaga02.modularhub.config.BaseApiIT;
import com.marcoaga02.modularhub.core.domain.model.Language;
import com.marcoaga02.modularhub.core.domain.model.User;
import com.marcoaga02.modularhub.core.domain.repository.UserRepository;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.TaskduleExceptionCodes;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.Project;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.ProjectRole;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.WorkflowState;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.ProjectMemberRepository;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.ProjectRepository;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.TaskRepository;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.WorkflowStateRepository;
import com.marcoaga02.modularhub.modules.taskdule.util.constant.TaskdulePermissions;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.stream.Stream;

import static com.marcoaga02.modularhub.fixture.ProjectFixtures.member;
import static com.marcoaga02.modularhub.fixture.ProjectFixtures.project;
import static com.marcoaga02.modularhub.fixture.UserFixtures.user;
import static com.marcoaga02.modularhub.fixture.WorkflowFixtures.state;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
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
    private WorkflowStateRepository workflowStateRepository;

    @Autowired
    private TaskRepository taskRepository;

    @Autowired
    private UserRepository userRepository;

    private Project alpha;

    private User member;

    private User outsider;

    @BeforeEach
    void setUp() {
        alpha = projectRepository.save(project("ALPHA"));
        WorkflowState todo = state(alpha, "To Do", 0);
        todo.setInitialState(true);
        workflowStateRepository.save(todo);
        Project beta = projectRepository.save(project("BETA"));
        member = userRepository.save(user("member", Language.IT));
        outsider = userRepository.save(user("outsider", Language.IT));
        projectMemberRepository.save(member(alpha, member, ProjectRole.MEMBER));
        projectMemberRepository.save(member(beta, outsider, ProjectRole.ADMIN));
    }

    @AfterEach
    void cleanUp() {
        projectMemberRepository.deleteAll();
        taskRepository.deleteAll();
        workflowStateRepository.deleteAll();
        projectRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void projects_shouldContainOnlyTheProjectsOfTheUserWithTheirRole() throws Exception {
        mockMvc.perform(get(PROJECTS).with(as(member)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].code", contains("ALPHA")))
                .andExpect(jsonPath("$[*].role", contains("MEMBER")));
    }

    @Test
    void projects_shouldContainEveryProjectAsAdmin_whenUserManagesAllProjects() throws Exception {
        mockMvc.perform(get(PROJECTS).with(jwtOf(member.getIdentityId(), TaskdulePermissions.PROJECT_MANAGE_ALL)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].code", containsInAnyOrder("ALPHA", "BETA")))
                .andExpect(jsonPath("$[*].role", contains("ADMIN", "ADMIN")));
    }

    @Test
    void createProject_shouldMakeTheCreatorAdminOfTheProject() throws Exception {
        mockMvc.perform(post(PROJECTS).with(jwtOf(member.getIdentityId(), TaskdulePermissions.PROJECT_CREATE))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"Gamma\", \"code\": \"GAMMA\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("ADMIN"));

        mockMvc.perform(get(PROJECTS).queryParam("text", "gamma").with(as(member)))
                .andExpect(jsonPath("$[*].role", contains("ADMIN")));
    }

    static Stream<Endpoint> memberEndpoints() {
        return Stream.of(
                new Endpoint(HttpMethod.GET, "", ""),
                new Endpoint(HttpMethod.GET, "/members", ""),
                new Endpoint(HttpMethod.GET, "/workflow", ""),
                new Endpoint(HttpMethod.GET, "/tasks", ""),
                new Endpoint(HttpMethod.POST, "/tasks", "{\"name\": \"Login page\"}"));
    }

    static Stream<Endpoint> adminEndpoints() {
        return Stream.of(
                new Endpoint(HttpMethod.PUT, "", "{\"name\": \"Renamed\"}"),
                new Endpoint(HttpMethod.DELETE, "", ""),
                new Endpoint(HttpMethod.GET, "/member-candidates", ""),
                new Endpoint(HttpMethod.POST, "/members", "{\"userIds\": [\"user-uuid\"], \"role\": \"ADMIN\"}"),
                new Endpoint(HttpMethod.PUT, "/members/user-uuid", "{\"role\": \"ADMIN\"}"),
                new Endpoint(HttpMethod.DELETE, "/members/user-uuid", ""),
                new Endpoint(HttpMethod.POST, "/workflow/states", STATE_BODY),
                new Endpoint(HttpMethod.PUT, "/workflow/states/state-uuid", STATE_BODY),
                new Endpoint(HttpMethod.DELETE, "/workflow/states/state-uuid", ""),
                new Endpoint(HttpMethod.PUT, "/workflow/states/order", "{\"stateIds\": []}"),
                new Endpoint(HttpMethod.PUT, "/workflow/transitions", "{\"transitions\": []}"));
    }

    @ParameterizedTest
    @MethodSource("memberEndpoints")
    void memberEndpoints_shouldSucceed_whenUserIsAMember(Endpoint endpoint) throws Exception {
        mockMvc.perform(endpoint.on(alpha).with(as(member)))
                .andExpect(status().is2xxSuccessful());
    }

    @ParameterizedTest
    @MethodSource("adminEndpoints")
    void adminEndpoints_shouldReturnForbidden_whenUserIsOnlyAMember(Endpoint endpoint) throws Exception {
        mockMvc.perform(endpoint.on(alpha).with(as(member)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value(TaskduleExceptionCodes.Model.Project.ADMIN_REQUIRED));
    }

    @ParameterizedTest
    @MethodSource({"memberEndpoints", "adminEndpoints"})
    void projectEndpoints_shouldReturnNotFound_whenUserIsNotAMember(Endpoint endpoint) throws Exception {
        mockMvc.perform(endpoint.on(alpha).with(as(outsider)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errorCode").value(TaskduleExceptionCodes.Model.Project.NOT_FOUND));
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
