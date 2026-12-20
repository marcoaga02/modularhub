package com.marcoaga02.modularhub.modules.taskdule.util.constant;

import com.marcoaga02.modularhub.core.domain.model.Language;

import java.util.List;
import java.util.Map;
import java.util.Set;

public final class DefaultWorkflowConstants {

    private DefaultWorkflowConstants() {
        /* This utility class should not be instantiated */
    }

    private static final int DRAFT = 0;
    private static final int TO_DO = 1;
    private static final int IN_PROGRESS = 2;
    private static final int DONE = 3;
    private static final int CANCELED = 4;

    public static final List<Map<Language, String>> STATE_NAMES = List.of(
            Map.of(Language.EN, "Draft", Language.IT, "Bozza"),
            Map.of(Language.EN, "To Do", Language.IT, "Da fare"),
            Map.of(Language.EN, "In Progress", Language.IT, "In corso"),
            Map.of(Language.EN, "Done", Language.IT, "Completato"),
            Map.of(Language.EN, "Canceled", Language.IT, "Annullato"));

    public static final int INITIAL_STATE = DRAFT;

    public static final Set<Integer> FINAL_STATES = Set.of(DONE, CANCELED);

    public static final Map<Integer, List<Integer>> TRANSITIONS = Map.of(
            DRAFT, List.of(TO_DO, CANCELED),
            TO_DO, List.of(DRAFT, IN_PROGRESS, CANCELED),
            IN_PROGRESS, List.of(TO_DO, DONE, CANCELED),
            DONE, List.of(IN_PROGRESS),
            CANCELED, List.of(TO_DO));
}
