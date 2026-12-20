package com.marcoaga02.modularhub.modules.taskdule.api.exception.workflow;

import com.marcoaga02.modularhub.core.api.exception.BadRequestException;
import com.marcoaga02.modularhub.core.domain.model.Language;
import com.marcoaga02.modularhub.modules.taskdule.api.exception.TaskduleExceptionCodes;

import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public class InvalidWorkflowStateTranslationsException extends BadRequestException {

    private InvalidWorkflowStateTranslationsException(String message, String errorCode, Set<Language> languages) {
        super(message + languages, errorCode, Map.of("languages", languages.stream()
                .map(language -> language.name().toLowerCase(Locale.ROOT))
                .sorted()
                .collect(Collectors.joining(", "))));
    }

    public static InvalidWorkflowStateTranslationsException missing(Set<Language> languages) {
        return new InvalidWorkflowStateTranslationsException("Missing workflow state translations for languages: ",
                TaskduleExceptionCodes.Model.WorkflowState.TRANSLATIONS_MISSING, languages);
    }

    public static InvalidWorkflowStateTranslationsException duplicated(Set<Language> languages) {
        return new InvalidWorkflowStateTranslationsException("Duplicated workflow state translations for languages: ",
                TaskduleExceptionCodes.Model.WorkflowState.TRANSLATIONS_DUPLICATED, languages);
    }
}
