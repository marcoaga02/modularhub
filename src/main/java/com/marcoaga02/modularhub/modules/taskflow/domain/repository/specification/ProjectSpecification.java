package com.marcoaga02.modularhub.modules.taskflow.domain.repository.specification;

import com.marcoaga02.modularhub.modules.taskflow.api.dto.ProjectCriteriaDTO;
import com.marcoaga02.modularhub.modules.taskflow.domain.model.Project;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

public class ProjectSpecification {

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

    private static Specification<Project> notDeleted() {
        return (root, query, cb) -> cb.isNull(root.get("deletedOn"));
    }

    private static Specification<Project> textSearch(String text) {
        String pattern = "%" + text.toLowerCase().trim() + "%";

        return (root, query, cb) -> cb.or(
                cb.like(cb.lower(root.get("name")), pattern),
                cb.like(cb.lower(root.get("code")), pattern)
        );
    }

}
