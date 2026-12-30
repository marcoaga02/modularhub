package com.marcoaga02.modularhub.modules.taskdule.api.controller;

import com.marcoaga02.modularhub.config.BaseApiIT;
import com.marcoaga02.modularhub.core.api.exception.CoreExceptionCodes;
import com.marcoaga02.modularhub.core.config.PermissionAuthoritiesConverter;
import com.marcoaga02.modularhub.core.domain.model.Language;
import com.marcoaga02.modularhub.core.domain.model.User;
import com.marcoaga02.modularhub.core.domain.repository.RoleRepository;
import com.marcoaga02.modularhub.core.domain.repository.UserRepository;
import com.marcoaga02.modularhub.core.util.constant.PaginationHeaders;
import com.marcoaga02.modularhub.core.util.constant.SecurityConstants;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.ProjectCreateRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.ProjectUpdateRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.TaskduleExceptionCodes;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.Project;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.ProjectMember;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.WorkflowState;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.ProjectMemberRepository;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.ProjectRepository;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.ProjectRoleRepository;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.WorkflowStateRepository;
import com.marcoaga02.modularhub.modules.taskdule.util.constant.TaskdulePermissions;
import com.marcoaga02.modularhub.modules.usermanagement.util.constant.UserManagementPermissions;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import tools.jackson.databind.ObjectMapper;

import static com.marcoaga02.modularhub.fixture.ProjectFixtures.member;
import static com.marcoaga02.modularhub.fixture.ProjectFixtures.project;
import static com.marcoaga02.modularhub.fixture.UserFixtures.user;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ProjectApiIT extends BaseApiIT {

    private static final String PROJECTS = "/taskdule/projects";
    private static final String JOINABLE_PROJECTS = "/taskdule/joinable-projects";
    private static final String PROJECT = "/taskdule/projects/{projectUuid}";
    private static final String MANAGER_IDENTITY_ID = "identity-project-manager";

    @Autowired
    private ProjectRepository projectRepository;

    @Autowired
    private ProjectMemberRepository projectMemberRepository;

    @Autowired
    private ProjectRoleRepository projectRoleRepository;

    @Autowired
    private WorkflowStateRepository workflowStateRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private PermissionAuthoritiesConverter permissionAuthoritiesConverter;

    @Autowired
    private ObjectMapper objectMapper;

    private Project alpha;

    private User manager;

    @BeforeEach
    void setUp() {
        manager = userRepository.save(user("project-manager", Language.IT));
        alpha = saveManaged("ALPHA");
    }

    @AfterEach
    void cleanUp() {
        projectMemberRepository.deleteAll();
        workflowStateRepository.deleteAll();
        projectRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Nested
    class Security {

        @Test
        void projects_shouldReturnUnauthorized_whenTokenIsMissing() throws Exception {
            mockMvc.perform(get(PROJECTS))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.errorCode").value(CoreExceptionCodes.Access.UNAUTHORIZED));
        }

        @Test
        void projects_shouldReturnOk_whenPermissionComesFromTheTaskduleSystemRole() throws Exception {
            User systemManager = saveWithSystemRole("manager", TaskdulePermissions.NAMESPACE);

            mockMvc.perform(get(PROJECTS).with(withPermissionsFromDatabase(systemManager)))
                    .andExpect(status().isOk());
        }

        @Test
        void projects_shouldReturnOk_whenPermissionComesFromTheAdminRole() throws Exception {
            User admin = saveWithSystemRole("admin", SecurityConstants.ADMIN_ROLE_CODE);

            mockMvc.perform(get(PROJECTS).with(withPermissionsFromDatabase(admin)))
                    .andExpect(status().isOk());
        }

        @Test
        void projects_shouldReturnForbidden_whenUserHasOnlyTheSystemRoleOfAnotherProvider() throws Exception {
            User userManager = saveWithSystemRole("user-manager", UserManagementPermissions.NAMESPACE);

            mockMvc.perform(get(PROJECTS).with(withPermissionsFromDatabase(userManager)))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.errorCode").value(CoreExceptionCodes.Access.DENIED));
        }

        @Test
        void createProject_shouldReturnForbidden_whenUserHasOnlyTheReadPermission() throws Exception {
            mockMvc.perform(post(PROJECTS)
                            .with(jwtOf(MANAGER_IDENTITY_ID, TaskdulePermissions.PROJECT_READ))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(createRequest("Beta", "BETA"))))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.errorCode").value(CoreExceptionCodes.Access.DENIED));

            assertThat(projectRepository.existsByCode("BETA")).isFalse();
        }

        private RequestPostProcessor withPermissionsFromDatabase(User user) {
            return SecurityMockMvcRequestPostProcessors.jwt()
                    .jwt(jwt -> jwt.subject(user.getIdentityId()))
                    .authorities(permissionAuthoritiesConverter);
        }
    }

    @Nested
    class GetAllProjects {

        @Test
        void getAllProjects_shouldReturnFilteredSortedPageWithPaginationHeaders() throws Exception {
            saveManaged("ALPHA2");
            saveManaged("BETA");

            mockMvc.perform(get(PROJECTS).with(asManager())
                            .param("text", "alpha")
                            .param("page", "0")
                            .param("size", "1")
                            .param("sort", "code,desc"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[*].code", contains("ALPHA2")))
                    .andExpect(header().string(PaginationHeaders.TOTAL_COUNT, "2"))
                    .andExpect(header().string(PaginationHeaders.TOTAL_PAGES, "2"))
                    .andExpect(header().string(PaginationHeaders.CURRENT_PAGE, "0"))
                    .andExpect(header().string(PaginationHeaders.PAGE_SIZE, "1"));
        }
    }

    @Nested
    class GetJoinableProjects {

        @Test
        void getJoinableProjects_shouldReturnTheFilteredProjectsTheUserIsNotAMemberOf() throws Exception {
            projectRepository.save(project("ALPHA2"));
            projectRepository.save(project("BETA"));

            mockMvc.perform(get(JOINABLE_PROJECTS).with(asManager()).param("text", "alpha"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[*].code", contains("ALPHA2")))
                    .andExpect(header().string(PaginationHeaders.TOTAL_COUNT, "1"));
        }
    }

    @Nested
    class GetProjectByUuid {

        @Test
        void getProjectByUuid_shouldReturnTheProject_whenProjectExists() throws Exception {
            mockMvc.perform(get(PROJECT, alpha.getUuid()).with(asManager()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(alpha.getUuid()))
                    .andExpect(jsonPath("$.name").value(alpha.getName()))
                    .andExpect(jsonPath("$.code").value("ALPHA"));
        }

        @Test
        void getProjectByUuid_shouldReturnNotFound_whenProjectIsDeleted() throws Exception {
            mockMvc.perform(delete(PROJECT, alpha.getUuid()).with(asManager()))
                    .andExpect(status().isNoContent());

            mockMvc.perform(get(PROJECT, alpha.getUuid()).with(asManager()))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.errorCode").value(TaskduleExceptionCodes.Model.Project.NOT_FOUND));
        }
    }

    @Nested
    class CreateProject {

        @Test
        void createProject_shouldPersistTheProjectAuditedWithCurrentIdentity() throws Exception {
            mockMvc.perform(json(post(PROJECTS), createRequest(" Beta ", "BETA")))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.id").isNotEmpty())
                    .andExpect(jsonPath("$.name").value("Beta"))
                    .andExpect(jsonPath("$.code").value("BETA"));

            Project saved = projectRepository.findAll().stream()
                    .filter(project -> project.getCode().equals("BETA"))
                    .findFirst()
                    .orElseThrow();
            assertThat(saved)
                    .extracting(Project::getName, Project::getCreatedBy)
                    .containsExactly("Beta", MANAGER_IDENTITY_ID);
            assertThat(saved.getCreatedOn()).isNotNull();
        }

        @Test
        void createProject_shouldCopyTheDefaultWorkflowInTheLanguageOfTheCreator() throws Exception {
            User creator = userRepository.save(user("creator", Language.IT));

            mockMvc.perform(post(PROJECTS)
                            .with(jwtOf(creator.getIdentityId(), TaskdulePermissions.PROJECT_CREATE))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(createRequest("Beta", "BETA"))))
                    .andExpect(status().isCreated());

            Project saved = projectRepository.findAll().stream()
                    .filter(project -> project.getCode().equals("BETA"))
                    .findFirst()
                    .orElseThrow();
            assertThat(workflowStateRepository.findAll())
                    .filteredOn(state -> state.getProject().getId().equals(saved.getId()))
                    .extracting(WorkflowState::getName)
                    .containsExactlyInAnyOrder("Bozza", "Da fare", "In corso", "Completato", "Annullato");
        }

        @Test
        void createProject_shouldMakeAdminsTheCreatorAndTheActiveUsersWhoJoinEveryProject() throws Exception {
            User joiner = saveWithSystemRole("joiner", TaskdulePermissions.NAMESPACE);
            User appAdmin = saveWithSystemRole("app-admin", SecurityConstants.ADMIN_ROLE_CODE);
            saveWithSystemRole("user-manager", UserManagementPermissions.NAMESPACE);

            mockMvc.perform(json(post(PROJECTS), createRequest("Beta", "BETA")))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.role.system").value(true));

            Project saved = projectRepository.findAll().stream()
                    .filter(project -> project.getCode().equals("BETA"))
                    .findFirst()
                    .orElseThrow();
            assertThat(projectMemberRepository.findMembers(saved))
                    .extracting(ProjectMember::getUser)
                    .containsExactlyInAnyOrder(manager, joiner, appAdmin);
        }

        @Test
        void createProject_shouldReturnConflict_whenNameDiffersOnlyByCase() throws Exception {
            mockMvc.perform(json(post(PROJECTS), createRequest(alpha.getName().toUpperCase(), "BETA")))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.errorCode").value(TaskduleExceptionCodes.Model.Project.ALREADY_EXISTS_NAME));
        }

        @Test
        void createProject_shouldReturnConflict_whenTheCodeBelongsToADeletedProject() throws Exception {
            mockMvc.perform(delete(PROJECT, alpha.getUuid()).with(asManager()))
                    .andExpect(status().isNoContent());

            mockMvc.perform(json(post(PROJECTS), createRequest("Another", alpha.getCode())))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.errorCode").value(TaskduleExceptionCodes.Model.Project.ALREADY_EXISTS_CODE))
                    .andExpect(jsonPath("$.params.value").value(alpha.getCode()));
        }

        @Test
        void createProject_shouldReuseTheNameOfADeletedProject() throws Exception {
            mockMvc.perform(delete(PROJECT, alpha.getUuid()).with(asManager()))
                    .andExpect(status().isNoContent());

            mockMvc.perform(json(post(PROJECTS), createRequest(alpha.getName(), "BETA")))
                    .andExpect(status().isCreated());
        }
    }

    @Nested
    class UpdateProject {

        @Test
        void updateProject_shouldPersistNameAndDescriptionAndKeepTheCode() throws Exception {
            String body = """
                    {"name": "Renamed", "description": "New description", "code": "OTHER"}
                    """;

            mockMvc.perform(put(PROJECT, alpha.getUuid()).with(asManager())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.name").value("Renamed"))
                    .andExpect(jsonPath("$.code").value(alpha.getCode()));

            Project updated = projectRepository.findByUuidAndDeletedOnIsNull(alpha.getUuid()).orElseThrow();
            assertThat(updated)
                    .extracting(Project::getName, Project::getDescription, Project::getCode, Project::getUpdatedBy)
                    .containsExactly("Renamed", "New description", alpha.getCode(), MANAGER_IDENTITY_ID);
        }

        @Test
        void updateProject_shouldAllowChangingOnlyTheCaseOfItsOwnName() throws Exception {
            mockMvc.perform(json(put(PROJECT, alpha.getUuid()), updateRequest(alpha.getName().toUpperCase())))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.name").value(alpha.getName().toUpperCase()));
        }

        @Test
        void updateProject_shouldReturnConflict_whenNameBelongsToAnotherProject() throws Exception {
            Project beta = saveManaged("BETA");

            mockMvc.perform(json(put(PROJECT, beta.getUuid()), updateRequest(alpha.getName())))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.errorCode").value(TaskduleExceptionCodes.Model.Project.ALREADY_EXISTS_NAME));
        }

        @Test
        void updateProject_shouldReturnNotFound_whenProjectIsDeleted() throws Exception {
            mockMvc.perform(delete(PROJECT, alpha.getUuid()).with(asManager()))
                    .andExpect(status().isNoContent());

            mockMvc.perform(json(put(PROJECT, alpha.getUuid()), updateRequest("Renamed")))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.errorCode").value(TaskduleExceptionCodes.Model.Project.NOT_FOUND));
        }
    }

    @Nested
    class DeleteProjectByUuid {

        @Test
        void deleteProjectByUuid_shouldSoftDeleteTheProjectHideItFromTheListsAndRemoveItsMembers() throws Exception {
            mockMvc.perform(delete(PROJECT, alpha.getUuid()).with(asManager()))
                    .andExpect(status().isNoContent());

            Project deleted = projectRepository.findById(alpha.getId()).orElseThrow();
            assertThat(deleted.getDeletedBy()).isEqualTo(MANAGER_IDENTITY_ID);
            assertThat(deleted.getDeletedOn()).isNotNull();
            mockMvc.perform(get(PROJECTS).with(asManager()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(0));
            mockMvc.perform(get(JOINABLE_PROJECTS).with(asManager()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(0));
            assertThat(projectMemberRepository.count()).isZero();
        }
    }

    private User saveWithSystemRole(String key, String code) {
        User user = user(key, Language.IT);
        user.getRoles().add(roleRepository.findByCode(code).orElseThrow());
        return userRepository.save(user);
    }

    private RequestPostProcessor asManager() {
        return jwtOf(MANAGER_IDENTITY_ID,
                TaskdulePermissions.PROJECT_CREATE,
                TaskdulePermissions.PROJECT_JOIN_ALL);
    }

    private Project saveManaged(String code) {
        Project project = projectRepository.save(project(code));
        projectMemberRepository.save(member(project, manager, projectRoleRepository.findByCode("ADMIN").orElseThrow()));
        return project;
    }

    private MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, Object body) {
        return request.with(asManager())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body));
    }

    private static ProjectCreateRequestDTO createRequest(String name, String code) {
        return new ProjectCreateRequestDTO().name(name).description("description").code(code);
    }

    private static ProjectUpdateRequestDTO updateRequest(String name) {
        return new ProjectUpdateRequestDTO().name(name).description("description");
    }
}
