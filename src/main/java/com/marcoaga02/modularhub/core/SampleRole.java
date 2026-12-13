package com.marcoaga02.modularhub.core;

import com.marcoaga02.modularhub.core.domain.model.Language;

import java.util.Map;
import java.util.Set;

public record SampleRole(Map<Language, RoleText> texts, Set<String> permissions) {
}
