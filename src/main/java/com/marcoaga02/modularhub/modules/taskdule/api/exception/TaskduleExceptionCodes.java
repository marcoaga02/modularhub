package com.marcoaga02.modularhub.modules.taskdule.api.exception;

public final class TaskduleExceptionCodes {

    private TaskduleExceptionCodes() {
        /* This utility class should not be instantiated */
    }

    public static final class Model {

        private Model() {
        }

        public static final class Project {

            public static final String NOT_FOUND = "exception.model.project.not-found";
            public static final String ALREADY_EXISTS_NAME = "exception.model.project.already-exists.name";
            public static final String ALREADY_EXISTS_CODE = "exception.model.project.already-exists.code";
            public static final String ADMIN_REQUIRED = "exception.model.project.admin-required";
            public static final String PERMISSION_REQUIRED = "exception.model.project.permission-required";

            private Project() {
            }
        }

        public static final class ProjectMember {

            public static final String NOT_FOUND = "exception.model.project-member.not-found";
            public static final String ALREADY_EXISTS = "exception.model.project-member.already-exists";
            public static final String ALREADY_JOINED = "exception.model.project-member.already-joined";
            public static final String NOT_ELIGIBLE = "exception.model.project-member.not-eligible";
            public static final String LAST_ADMIN = "exception.model.project-member.last-admin";

            private ProjectMember() {
            }
        }

        public static final class ProjectRole {

            public static final String IN_USE = "exception.model.project-role.in-use";

            private ProjectRole() {
            }
        }

        public static final class Task {

            public static final String NOT_FOUND = "exception.model.task.not-found";
            public static final String ASSIGNEE_NOT_MEMBER = "exception.model.task.assignee-not-member";
            public static final String TRANSITION_NOT_ALLOWED = "exception.model.task.transition-not-allowed";

            private Task() {
            }
        }

        public static final class WorkflowState {

            public static final String NOT_FOUND = "exception.model.workflow-state.not-found";
            public static final String ALREADY_EXISTS = "exception.model.workflow-state.already-exists";
            public static final String INITIAL_NOT_DELETABLE = "exception.model.workflow-state.initial.not-deletable";
            public static final String INITIAL_REQUIRED = "exception.model.workflow-state.initial.required";
            public static final String INITIAL_AND_FINAL = "exception.model.workflow-state.initial-and-final";
            public static final String LAST_FINAL = "exception.model.workflow-state.last-final";
            public static final String INVALID_ORDER = "exception.model.workflow-state.invalid-order";
            public static final String TRANSLATIONS_MISSING = "exception.model.workflow-state.translations-missing";
            public static final String TRANSLATIONS_DUPLICATED =
                    "exception.model.workflow-state.translations-duplicated";
            public static final String TARGET_REQUIRED = "exception.model.workflow-state.target.required";
            public static final String TARGET_INVALID = "exception.model.workflow-state.target.invalid";

            private WorkflowState() {
            }
        }

        public static final class WorkflowTransition {

            public static final String SELF_LOOP = "exception.model.workflow-transition.self-loop";
            public static final String UNKNOWN_STATE = "exception.model.workflow-transition.unknown-state";

            private WorkflowTransition() {
            }
        }
    }
}
