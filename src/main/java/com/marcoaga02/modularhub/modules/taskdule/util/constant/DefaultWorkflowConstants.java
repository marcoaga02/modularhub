package com.marcoaga02.modularhub.modules.taskdule.util.constant;

import com.marcoaga02.modularhub.core.domain.model.Language;

import java.util.List;
import java.util.Map;

public final class DefaultWorkflowConstants {

    private DefaultWorkflowConstants() {
        /* This utility class should not be instantiated */
    }

    public static final List<Map<Language, String>> STATE_NAMES = List.of(
            Map.of(Language.EN, "To Do", Language.IT, "Da fare"),
            Map.of(Language.EN, "In Progress", Language.IT, "In corso"),
            Map.of(Language.EN, "Done", Language.IT, "Completato"));
}
