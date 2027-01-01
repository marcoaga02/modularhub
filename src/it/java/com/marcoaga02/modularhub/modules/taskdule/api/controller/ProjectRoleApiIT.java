package com.marcoaga02.modularhub.modules.taskdule.api.controller;

import com.marcoaga02.modularhub.config.BaseApiIT;
import com.marcoaga02.modularhub.core.api.dto.LanguageDTO;
import com.marcoaga02.modularhub.core.api.dto.RoleTranslationDTO;
import com.marcoaga02.modularhub.core.api.exception.CoreExceptionCodes;
import com.marcoaga02.modularhub.core.domain.model.Language;
import com.marcoaga02.modularhub.core.domain.model.User;
import com.marcoaga02.modularhub.core.domain.repository.UserRepository;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.ProjectPermissionDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.ProjectRoleRequestDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.TaskduleExceptionCodes;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.Project;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.ProjectPermission;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.ProjectRole;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.ProjectMemberRepository;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.ProjectRepository;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.ProjectRoleRepository;
import com.marcoaga02.modularhub.modules.taskdule.util.constant.TaskdulePermissions;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Set;

import static com.marcoaga02.modularhub.fixture.ProjectFixtures.member;
import static com.marcoaga02.modularhub.fixture.ProjectFixtures.project;
import static com.marcoaga02.modularhub.fixture.ProjectFixtures.projectRole;
import static com.marcoaga02.modularhub.fixture.UserFixtures.user;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ProjectRoleApiIT extends BaseApiIT {

    private static final String ROLES = "/taskdule/project-roles";
    private static final String ROLE = ROLES + "/{roleUuid}";
    private static final String PROJECT = "/taskdule/projects/{projectUuid}";

    @Autowired
    private ProjectRoleRepository projectRoleRepository;

    @Autowired
    private ProjectMemberRepository projectMemberRepository;

    @Autowired
    private ProjectRepository projectRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ObjectMapper objectMapper;

    private List<ProjectRole> defaultRoles;

    private ProjectRole admin;

    private ProjectRole custom;

    private Project alpha;

    private User mario;

    @BeforeEach
    void setUp() {
        defaultRoles = projectRoleRepository.findAll();
        admin = projectRoleRepository.findByCode("ADMIN").orElseThrow();
        custom = projectRoleRepository.save(projectRole("custom", ProjectPermission.TASK_CREATE));
        alpha = projectRepository.save(project("ALPHA"));
        mario = userRepository.save(user("mario", Language.IT));
        projectMemberRepository.save(member(alpha, mario, custom));
    }

    @AfterEach
    void cleanUp() {
        projectMemberRepository.deleteAll();
        projectRepository.deleteAll();
        userRepository.deleteAll();
        projectRoleRepository.deleteAll(projectRoleRepository.findAll().stream()
                .filter(role -> !defaultRoles.contains(role))
                .toList());
    }

    @Test
    void getAllProjectRoles_shouldReturnTheAdminFirstWithEveryPermissionAndTheMemberCounts() throws Exception {
        mockMvc.perform(get(ROLES).with(jwtOf(mario.getIdentityId(), TaskdulePermissions.PROJECT_READ)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].translations[?(@.language == 'en')].name",
                        contains("Administrator", "Coordinator", "Member", "Observer", "custom")))
                .andExpect(jsonPath("$[*].admin", contains(true, false, false, false, false)))
                .andExpect(jsonPath("$[*].system", contains(true, false, false, false, false)))
                .andExpect(jsonPath("$[*].memberCount", contains(0, 0, 0, 0, 1)))
                .andExpect(jsonPath("$[0].permissions", hasSize(ProjectPermission.values().length)));
    }

    @Test
    void createProjectRole_shouldPersistTheRoleWithItsPermissions() throws Exception {
        mockMvc.perform(json(post(ROLES), request("Editor", ProjectPermissionDTO.TASK_UPDATE)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.system").value(false))
                .andExpect(jsonPath("$.permissions", contains("TASK_UPDATE")))
                .andExpect(jsonPath("$.memberCount").value(0));

        assertThat(projectRoleRepository.findByTranslatedName(Language.IT, "Editor").orElseThrow().getPermissions())
                .containsExactly(ProjectPermission.TASK_UPDATE);
    }

    @Test
    void createProjectRole_shouldReturnConflict_whenTheNameDiffersOnlyByCase() throws Exception {
        mockMvc.perform(json(post(ROLES), request("CUSTOM", ProjectPermissionDTO.TASK_UPDATE)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value(CoreExceptionCodes.Model.Role.ALREADY_EXISTS));
    }

    @Test
    void updateProjectRole_shouldChangeWhatItsMembersCanDo() throws Exception {
        mockMvc.perform(json(put(ROLE, custom.getUuid()), request("Renamer", ProjectPermissionDTO.PROJECT_UPDATE)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.memberCount").value(1));

        mockMvc.perform(get(PROJECT, alpha.getUuid())
                        .with(jwtOf(mario.getIdentityId(), TaskdulePermissions.PROJECT_READ)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.permissions", contains("PROJECT_UPDATE")));
    }

    @Test
    void updateProjectRole_shouldReturnConflict_whenRoleIsAdmin() throws Exception {
        mockMvc.perform(json(put(ROLE, admin.getUuid()), request("Boss", ProjectPermissionDTO.TASK_UPDATE)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value(CoreExceptionCodes.Model.Role.SYSTEM_NOT_EDITABLE));
    }

    @Test
    void deleteProjectRole_shouldReturnConflictWithTheMemberCount_whenRoleIsInUse() throws Exception {
        mockMvc.perform(delete(ROLE, custom.getUuid()).with(asRoleManager()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value(TaskduleExceptionCodes.Model.ProjectRole.IN_USE))
                .andExpect(jsonPath("$.params.count").value(1));

        assertThat(projectRoleRepository.findByUuid(custom.getUuid())).isPresent();
    }

    @Test
    void deleteProjectRole_shouldDeleteTheRole_whenTheOnlyProjectUsingItIsDeleted() throws Exception {
        User anna = userRepository.save(user("anna", Language.IT));
        projectMemberRepository.save(member(alpha, anna, admin));
        mockMvc.perform(delete(PROJECT, alpha.getUuid())
                        .with(jwtOf(anna.getIdentityId(), TaskdulePermissions.PROJECT_READ)))
                .andExpect(status().isNoContent());

        mockMvc.perform(delete(ROLE, custom.getUuid()).with(asRoleManager()))
                .andExpect(status().isNoContent());

        assertThat(projectRoleRepository.findByUuid(custom.getUuid())).isEmpty();
    }

    private static RequestPostProcessor asRoleManager() {
        return jwtOf("role-manager", TaskdulePermissions.PROJECT_ROLE_MANAGE);
    }

    private MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, Object body) {
        return request.with(asRoleManager())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body));
    }

    private static ProjectRoleRequestDTO request(String name, ProjectPermissionDTO... permissions) {
        return new ProjectRoleRequestDTO()
                .translations(List.of(
                        new RoleTranslationDTO().language(LanguageDTO.EN).name(name).description("description"),
                        new RoleTranslationDTO().language(LanguageDTO.IT).name(name).description("descrizione")))
                .permissions(Set.of(permissions));
    }
}
