package com.marcoaga02.modularhub.core.domain.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "user_preferences")
public class AccountPreferences extends BaseEntity {

    @Enumerated(EnumType.STRING)
    @Column(name = "language")
    private Language language;

    @Override
    protected Class<? extends BaseEntity> getEntityClass() {
        return AccountPreferences.class;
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
