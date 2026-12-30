package com.marcoaga02.modularhub.modules.taskdule.domain.model;

import com.marcoaga02.modularhub.core.domain.model.BaseEntity;
import com.marcoaga02.modularhub.core.domain.model.RoleTranslation;
import com.marcoaga02.modularhub.modules.taskdule.util.constant.ProjectRoleConstants;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;

@Getter
@Setter
@Entity
@Table(name = "project_roles")
public class ProjectRole extends BaseEntity {

    @Column(name = "code", unique = true, updatable = false)
    private String code;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "project_role_translations", joinColumns = @JoinColumn(name = "project_role_id"),
            uniqueConstraints = @UniqueConstraint(columnNames = {"language", "name"}))
    private Set<RoleTranslation> translations = new HashSet<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "project_role_permissions", joinColumns = @JoinColumn(name = "project_role_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "permission", nullable = false, length = 30)
    private Set<ProjectPermission> permissions = new HashSet<>();

    @Override
    protected Class<? extends BaseEntity> getEntityClass() {
        return ProjectRole.class;
    }

    @Override
    public boolean equals(Object obj) {
        return super.equals(obj);
    }

    @Override
    public int hashCode() {
        return super.hashCode();
    }

    @Override
    public String toString() {
        return super.toString();
    }

    public Set<ProjectPermission> getPermissions() {
        return isAdmin() ? EnumSet.allOf(ProjectPermission.class) : permissions;
    }

    public boolean isAdmin() {
        return ProjectRoleConstants.ADMIN_CODE.equals(code);
    }

    public boolean isSystem() {
        return code != null;
    }
}
