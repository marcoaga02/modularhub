package com.marcoaga02.modularhub.modules.taskdule.domain.model;

import java.util.Set;

public interface WorkflowNode<S extends WorkflowNode<S>> {

    String getUuid();

    int getPosition();

    void setPosition(int position);

    boolean isInitialState();

    void setInitialState(boolean initialState);

    boolean isFinalState();

    void setFinalState(boolean finalState);

    Set<S> getTargets();
}
