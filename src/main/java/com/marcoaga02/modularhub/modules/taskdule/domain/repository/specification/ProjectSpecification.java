package com.marcoaga02.modularhub.modules.taskdule.domain.repository.specification;

import com.marcoaga02.modularhub.modules.taskdule.api.dto.ProjectCriteriaDTO;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.Project;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.ProjectMember;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

import static com.marcoaga02.modularhub.core.util.SearchUtils.containsIgnoreCase;

public final class ProjectSpecification {

    private ProjectSpecification() {
    }

    public static Specification<Project> byCriteria(ProjectCriteriaDTO criteria) {
        Specification<Project> spec = Specification.where(notDeleted());

        if (criteria == null) {
            return spec;
        }

        if (StringUtils.hasText(criteria.getText())) {
            spec = spec.and(textSearch(criteria.getText()));
        }

        return spec;
    }

    public static Specification<Project> hasMember(String identityId) {
        return (root, query, cb) -> {
            Subquery<Integer> memberships = query.subquery(Integer.class);
            Root<ProjectMember> member = memberships.from(ProjectMember.class);

            return cb.exists(memberships.select(cb.literal(1)).where(
                    cb.equal(member.get("project"), root),
                    cb.equal(member.get("user").get("identityId"), identityId)));
        };
    }

    private static Specification<Project> notDeleted() {
        return (root, query, cb) -> cb.isNull(root.get("deletedOn"));
    }

    private static Specification<Project> textSearch(String text) {
        return (root, query, cb) -> cb.or(
                containsIgnoreCase(cb, root.get("name"), text),
                containsIgnoreCase(cb, root.get("code"), text)
        );
    }

}
