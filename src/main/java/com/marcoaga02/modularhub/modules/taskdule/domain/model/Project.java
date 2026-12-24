package com.marcoaga02.modularhub.modules.taskdule.domain.model;

import com.marcoaga02.modularhub.core.domain.model.AuditableEntity;
import com.marcoaga02.modularhub.core.domain.model.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.ColumnDefault;

@Getter
@Setter
@Entity
@Table(name = "projects")
public class Project extends AuditableEntity {

    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @Column(name = "description", length = 500)
    private String description;

    @Column(name = "code", nullable = false, unique = true, updatable = false, length = 10)
    private String code;

    @ColumnDefault("0")
    @Column(name = "last_task_number", nullable = false)
    private int lastTaskNumber;

    @Override
    protected Class<? extends BaseEntity> getEntityClass() {
        return Project.class;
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
}
