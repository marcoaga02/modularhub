package com.marcoaga02.modularhub.modules.taskdule.domain.repository.specification;

import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskCriteriaDTO;
import com.marcoaga02.modularhub.modules.taskdule.api.dto.TaskPriorityDTO;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.Project;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.Task;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.TaskPriority;
import jakarta.persistence.criteria.JoinType;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.util.List;

import static com.marcoaga02.modularhub.core.util.SearchUtils.containsIgnoreCase;

public final class TaskSpecification {

    private TaskSpecification() {
    }

    public static Specification<Task> byCriteria(Project project, TaskCriteriaDTO criteria) {
        Specification<Task> spec = Specification.where(ofProject(project)).and(notDeleted());

        if (!CollectionUtils.isEmpty(criteria.getStateIds())) {
            spec = spec.and(inStates(criteria.getStateIds()));
        }

        if (!CollectionUtils.isEmpty(criteria.getPriorities())) {
            spec = spec.and(withPriorities(criteria.getPriorities()));
        }

        if (StringUtils.hasText(criteria.getText())) {
            spec = spec.and(textSearch(project, criteria.getText()));
        }

        return spec.and(byAssignment(criteria));
    }

    private static Specification<Task> byAssignment(TaskCriteriaDTO criteria) {
        Specification<Task> spec = Specification.unrestricted();

        if (!CollectionUtils.isEmpty(criteria.getAssigneeIds())) {
            spec = spec.or(assignedTo(criteria.getAssigneeIds()));
        }

        if (Boolean.TRUE.equals(criteria.getUnassigned())) {
            spec = spec.or(unassigned());
        }

        return spec;
    }

    private static Specification<Task> ofProject(Project project) {
        return (root, query, cb) -> cb.equal(root.get("project"), project);
    }

    private static Specification<Task> notDeleted() {
        return (root, query, cb) -> cb.isNull(root.get("deletedOn"));
    }

    private static Specification<Task> inStates(List<String> stateIds) {
        return (root, query, cb) -> root.get("state").get("uuid").in(stateIds);
    }

    private static Specification<Task> withPriorities(List<TaskPriorityDTO> priorities) {
        List<TaskPriority> values = priorities.stream().map(TaskPriorityDTO::name).map(TaskPriority::valueOf).toList();

        return (root, query, cb) -> root.get("priority").in(values);
    }

    private static Specification<Task> assignedTo(List<String> userIds) {
        return (root, query, cb) -> root.join("assignee", JoinType.LEFT).get("uuid").in(userIds);
    }

    private static Specification<Task> unassigned() {
        return (root, query, cb) -> cb.isNull(root.get("assignee"));
    }

    private static Specification<Task> textSearch(Project project, String text) {
        return (root, query, cb) -> cb.or(
                containsIgnoreCase(cb, root.get("name"), text),
                containsIgnoreCase(cb, cb.concat(project.getCode() + "-", root.get("number").as(String.class)), text)
        );
    }

}
