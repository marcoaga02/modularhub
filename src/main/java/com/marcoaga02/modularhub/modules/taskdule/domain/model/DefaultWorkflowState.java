package com.marcoaga02.modularhub.modules.taskdule.domain.model;

import com.marcoaga02.modularhub.core.domain.model.BaseEntity;
import com.marcoaga02.modularhub.core.domain.model.Language;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;

import java.util.HashSet;
import java.util.Set;

@Getter
@Setter
@Entity
@Table(name = "default_workflow_states")
public class DefaultWorkflowState extends BaseEntity implements WorkflowNode<DefaultWorkflowState> {

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "default_workflow_state_translations", joinColumns = @JoinColumn(name = "state_id"),
            uniqueConstraints = @UniqueConstraint(columnNames = {"language", "name"}))
    private Set<DefaultWorkflowStateTranslation> translations = new HashSet<>();

    @Column(name = "position", nullable = false)
    private int position;

    @Column(name = "initial_state", nullable = false)
    private boolean initialState;

    @Column(name = "final_state", nullable = false)
    private boolean finalState;

    @ManyToMany
    @JoinTable(name = "default_workflow_transitions",
            joinColumns = @JoinColumn(name = "from_state_id"),
            inverseJoinColumns = @JoinColumn(name = "to_state_id"))
    private Set<DefaultWorkflowState> targets = new HashSet<>();

    public String getName(Language language) {
        return translations.stream()
                .filter(translation -> translation.getLanguage() == language)
                .map(DefaultWorkflowStateTranslation::getName)
                .findFirst()
                .orElseThrow();
    }

    @Override
    protected Class<? extends BaseEntity> getEntityClass() {
        return DefaultWorkflowState.class;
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
