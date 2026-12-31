package com.marcoaga02.modularhub.modules.taskdule.domain.repository.specification;

import com.marcoaga02.modularhub.core.domain.model.Role;
import com.marcoaga02.modularhub.core.domain.model.User;
import com.marcoaga02.modularhub.core.util.constant.SecurityConstants;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.Project;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.ProjectMember;
import com.marcoaga02.modularhub.modules.taskdule.util.constant.TaskdulePermissions;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.jpa.domain.Specification;

import java.util.Collection;
import java.util.List;

public final class ProjectCandidateSpecification {

    private ProjectCandidateSpecification() {
    }

    public static Specification<User> byProject(Project project) {
        return Specification.where(active()).and(withAnyPermission(TaskdulePermissions.ALL))
                .and(notMemberOf(project));
    }

    public static Specification<User> byPermission(String permission) {
        return active().and(withAnyPermission(List.of(permission)));
    }

    public static Specification<User> byUuids(Project project, Collection<String> userUuids) {
        return byProject(project).and((root, query, cb) -> root.get("uuid").in(userUuids));
    }

    private static Specification<User> active() {
        return (root, query, cb) -> cb.and(cb.isTrue(root.get("enabled")), cb.isNull(root.get("deletedOn")));
    }

    private static Specification<User> withAnyPermission(Collection<String> permissions) {
        return (root, query, cb) -> {
            Subquery<Integer> grants = query.subquery(Integer.class);
            Join<User, Role> role = grants.correlate(root).join("roles");
            Join<Role, String> permission = role.join("permissions", JoinType.LEFT);

            return cb.exists(grants.select(cb.literal(1)).where(cb.or(
                    role.get("code").in(SecurityConstants.ADMIN_ROLE_CODE, TaskdulePermissions.NAMESPACE),
                    permission.in(permissions))));
        };
    }

    private static Specification<User> notMemberOf(Project project) {
        return (root, query, cb) -> {
            Subquery<Integer> memberships = query.subquery(Integer.class);
            Root<ProjectMember> member = memberships.from(ProjectMember.class);

            return cb.not(cb.exists(memberships.select(cb.literal(1)).where(
                    cb.equal(member.get("project"), project),
                    cb.equal(member.get("user"), root))));
        };
    }

}
