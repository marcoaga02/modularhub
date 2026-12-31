package com.marcoaga02.modularhub.modules.usermanagement.domain.repository.specification;

import com.marcoaga02.modularhub.core.domain.model.User;
import com.marcoaga02.modularhub.modules.usermanagement.api.dto.UserCriteriaDTO;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Path;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

import static com.marcoaga02.modularhub.core.util.SearchUtils.containsIgnoreCase;

public final class UserSpecification {

    private UserSpecification() {
    }

    public static Specification<User> byCriteria(UserCriteriaDTO criteria) {
        Specification<User> spec = Specification.where(notDeleted());

        if (criteria == null) {
            return spec;
        }

        if (StringUtils.hasText(criteria.getText())) {
            spec = spec.and(textSearch(criteria.getText()));
        }

        return spec;
    }

    private static Specification<User> notDeleted() {
        return (root, query, cb) -> cb.isNull(root.get("deletedOn"));
    }

    private static Specification<User> textSearch(String text) {
        return (root, query, cb) -> cb.or(
                containsIgnoreCase(cb, root.get("firstname"), text),
                containsIgnoreCase(cb, root.get("lastname"), text),
                containsIgnoreCase(cb, root.get("email"), text),
                containsIgnoreCase(cb, root.get("username"), text),
                containsIgnoreCase(cb, joinWithSpace(cb, root.get("firstname"), root.get("lastname")), text),
                containsIgnoreCase(cb, joinWithSpace(cb, root.get("lastname"), root.get("firstname")), text)
        );
    }

    private static Expression<String> joinWithSpace(CriteriaBuilder cb, Path<String> first, Path<String> second) {
        return cb.concat(cb.concat(first, " "), second);
    }

}
