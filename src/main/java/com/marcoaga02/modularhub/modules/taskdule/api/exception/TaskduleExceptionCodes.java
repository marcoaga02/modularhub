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

            private Project() {
            }
        }
    }
}
