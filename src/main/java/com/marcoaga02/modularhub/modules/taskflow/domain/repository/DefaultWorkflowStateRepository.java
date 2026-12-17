package com.marcoaga02.modularhub.modules.taskflow.domain.repository;

import com.marcoaga02.modularhub.modules.taskflow.domain.model.DefaultWorkflowState;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DefaultWorkflowStateRepository extends JpaRepository<DefaultWorkflowState, Long> {

    @Override
    @EntityGraph(attributePaths = "targets")
    List<DefaultWorkflowState> findAll();

}
