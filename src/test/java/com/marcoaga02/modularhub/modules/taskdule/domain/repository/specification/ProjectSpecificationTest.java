package com.marcoaga02.modularhub.modules.taskdule.domain.repository.specification;

import com.marcoaga02.modularhub.config.BaseRepositoryTest;
import com.marcoaga02.modularhub.core.domain.model.Language;
import com.marcoaga02.modularhub.core.domain.model.User;
import com.marcoaga02.modularhub.core.domain.repository.UserRepository;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.ProjectCriteriaDTO;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.Project;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.ProjectRole;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.ProjectMemberRepository;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.ProjectRepository;
import com.marcoaga02.modularhub.modules.taskdule.domain.repository.ProjectRoleRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.OffsetDateTime;

import static com.marcoaga02.modularhub.fixture.ProjectFixtures.member;
import static com.marcoaga02.modularhub.fixture.ProjectFixtures.projectAdminRole;
import static com.marcoaga02.modularhub.fixture.ProjectFixtures.projectRole;
import static com.marcoaga02.modularhub.fixture.UserFixtures.user;
import static org.assertj.core.api.Assertions.assertThat;

class ProjectSpecificationTest extends BaseRepositoryTest {

    @Autowired
    private ProjectRepository projectRepository;

    @Autowired
    private ProjectRoleRepository projectRoleRepository;

    @Autowired
    private ProjectMemberRepository projectMemberRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void byCriteria_shouldReturnOnlyTheNotDeletedProjects_whenCriteriaIsNull() {
        Project active = save("Alpha", "ALPHA", null);
        save("Beta", "BETA", OffsetDateTime.now());

        assertThat(projectRepository.findAll(ProjectSpecification.byCriteria(null)))
                .extracting(Project::getUuid)
                .containsExactly(active.getUuid());
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "  "})
    void byCriteria_shouldNotFilterByText_whenTextIsMissingOrBlank(String text) {
        Project alpha = save("Alpha", "ALPHA", null);
        Project beta = save("Beta", "BETA", null);

        assertThat(projectRepository.findAll(ProjectSpecification.byCriteria(new ProjectCriteriaDTO(text))))
                .extracting(Project::getUuid)
                .containsExactlyInAnyOrder(alpha.getUuid(), beta.getUuid());
    }

    @Test
    void byCriteria_shouldMatchTheNameIgnoringCaseAndSurroundingSpaces() {
        Project match = save("Website redesign", "WEB", null);
        save("Mobile app", "MOB", null);

        assertThat(projectRepository.findAll(ProjectSpecification.byCriteria(new ProjectCriteriaDTO(" SITE\t"))))
                .extracting(Project::getUuid)
                .containsExactly(match.getUuid());
    }

    @Test
    void byCriteria_shouldMatchTheCodeIgnoringCase() {
        Project match = save("Alpha", "MH", null);
        save("Beta", "BETA", null);

        assertThat(projectRepository.findAll(ProjectSpecification.byCriteria(new ProjectCriteriaDTO("mh"))))
                .extracting(Project::getUuid)
                .containsExactly(match.getUuid());
    }

    @Test
    void byCriteria_shouldMatchTheWildcardsLiterally() {
        Project match = save("Sales 10%", "SALES", null);
        save("Sales 100", "OTHER", null);

        assertThat(projectRepository.findAll(ProjectSpecification.byCriteria(new ProjectCriteriaDTO("10%"))))
                .extracting(Project::getUuid)
                .containsExactly(match.getUuid());
    }

    @Test
    void byCriteria_shouldExcludeTheDeletedProjects_whenTheyMatchTheText() {
        Project active = save("Alpha one", "ALPHA1", null);
        save("Alpha two", "ALPHA2", OffsetDateTime.now());

        assertThat(projectRepository.findAll(ProjectSpecification.byCriteria(new ProjectCriteriaDTO("alpha"))))
                .extracting(Project::getUuid)
                .containsExactly(active.getUuid());
    }

    @Test
    void byCriteria_shouldReturnEmpty_whenNoProjectMatchesTheText() {
        save("Alpha", "ALPHA", null);

        assertThat(projectRepository.findAll(ProjectSpecification.byCriteria(new ProjectCriteriaDTO("gamma"))))
                .isEmpty();
    }

    @Test
    void hasMember_shouldReturnOnlyTheProjectsOfTheUser() {
        Project alpha = save("Alpha", "ALPHA", null);
        Project beta = save("Beta", "BETA", null);
        save("Gamma", "GAMMA", null);
        User mario = userRepository.save(user("mario", Language.IT));
        User luisa = userRepository.save(user("luisa", Language.IT));
        ProjectRole admin = projectRoleRepository.save(projectAdminRole());
        ProjectRole memberRole = projectRoleRepository.save(projectRole("member"));
        projectMemberRepository.save(member(alpha, mario, memberRole));
        projectMemberRepository.save(member(alpha, luisa, admin));
        projectMemberRepository.save(member(beta, luisa, admin));

        assertThat(projectRepository.findAll(ProjectSpecification.hasMember(mario.getIdentityId())))
                .extracting(Project::getUuid)
                .containsExactly(alpha.getUuid());
    }

    private Project save(String name, String code, OffsetDateTime deletedOn) {
        Project project = new Project();
        project.setName(name);
        project.setCode(code);
        project.setDeletedOn(deletedOn);
        projectRepository.save(project);

        entityManager.flush();
        entityManager.clear();

        return project;
    }
}
