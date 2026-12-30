package com.marcoaga02.modularhub.core.domain.model;

import com.marcoaga02.modularhub.core.RoleText;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
@ToString
@Embeddable
public class RoleTranslation {

    @Enumerated(EnumType.STRING)
    @Column(name = "language", nullable = false, length = 2)
    private Language language;

    @Column(name = "name", nullable = false, length = 60)
    private String name;

    @Column(name = "description", nullable = false, length = 500)
    private String description;

    public static Set<RoleTranslation> fromTexts(Map<Language, RoleText> texts) {
        return texts.entrySet().stream()
                .map(entry -> new RoleTranslation(
                        entry.getKey(), entry.getValue().name(), entry.getValue().description()))
                .collect(Collectors.toSet());
    }
}
