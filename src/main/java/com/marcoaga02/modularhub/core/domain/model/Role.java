package com.marcoaga02.modularhub.core.domain.model;

import com.marcoaga02.modularhub.core.util.constant.SecurityConstants;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;

import java.util.HashSet;
import java.util.Set;

@Getter
@Setter
@Entity
@Table(name = "roles")
public class Role extends BaseEntity {

    @Column(name = "code", unique = true, updatable = false)
    private String code;

    @Column(name = "namespace", nullable = false, updatable = false)
    private String namespace;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "role_translations", joinColumns = @JoinColumn(name = "role_id"),
            uniqueConstraints = @UniqueConstraint(columnNames = {"language", "name"}))
    private Set<RoleTranslation> translations = new HashSet<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "role_permissions", joinColumns = @JoinColumn(name = "role_id"))
    @Column(name = "permission", nullable = false)
    private Set<String> permissions = new HashSet<>();

    @Override
    protected Class<? extends BaseEntity> getEntityClass() {
        return Role.class;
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

    public boolean isAdmin() {
        return SecurityConstants.ADMIN_ROLE_CODE.equals(code);
    }

    public boolean isSystem() {
        return code != null;
    }
}
