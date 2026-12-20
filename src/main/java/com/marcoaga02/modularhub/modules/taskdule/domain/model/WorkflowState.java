package com.marcoaga02.modularhub.modules.taskdule.domain.model;

import com.marcoaga02.modularhub.core.domain.model.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;

import java.util.HashSet;
import java.util.Set;

@Getter
@Setter
@Entity
@Table(name = "workflow_states", uniqueConstraints = @UniqueConstraint(columnNames = {"project_id", "name"}))
public class WorkflowState extends BaseEntity implements WorkflowNode<WorkflowState> {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false, updatable = false)
    private Project project;

    @Column(name = "name", nullable = false, length = 50)
    private String name;

    @Column(name = "position", nullable = false)
    private int position;

    @Column(name = "initial_state", nullable = false)
    private boolean initialState;

    @Column(name = "final_state", nullable = false)
    private boolean finalState;

    @ManyToMany
    @JoinTable(name = "workflow_transitions",
            joinColumns = @JoinColumn(name = "from_state_id"),
            inverseJoinColumns = @JoinColumn(name = "to_state_id"))
    private Set<WorkflowState> targets = new HashSet<>();

    @Override
    protected Class<? extends BaseEntity> getEntityClass() {
        return WorkflowState.class;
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
