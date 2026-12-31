package com.marcoaga02.modularhub.core.util;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Predicate;

import java.util.Locale;

public final class SearchUtils {

    private static final String ESCAPE = "\\";

    private SearchUtils() {
    }

    public static Predicate containsIgnoreCase(CriteriaBuilder cb, Expression<String> field, String text) {
        String pattern = "%" + escapeWildcards(text.strip().toLowerCase(Locale.ROOT)) + "%";

        return cb.like(cb.lower(field), pattern, ESCAPE.charAt(0));
    }

    private static String escapeWildcards(String text) {
        return text.replace(ESCAPE, ESCAPE + ESCAPE)
                .replace("%", ESCAPE + "%")
                .replace("_", ESCAPE + "_");
    }
}
