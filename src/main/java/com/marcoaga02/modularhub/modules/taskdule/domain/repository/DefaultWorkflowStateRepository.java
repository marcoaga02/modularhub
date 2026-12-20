package com.marcoaga02.modularhub.modules.taskdule.domain.repository;

import com.marcoaga02.modularhub.modules.taskdule.domain.model.DefaultWorkflowState;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DefaultWorkflowStateRepository extends JpaRepository<DefaultWorkflowState, Long> {

    @EntityGraph(attributePaths = "targets", type = EntityGraph.EntityGraphType.LOAD)
    List<DefaultWorkflowState> findAllByOrderByPosition();

}
