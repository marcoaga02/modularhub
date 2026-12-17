package com.marcoaga02.modularhub.modules.taskflow.domain.repository;

import com.marcoaga02.modularhub.modules.taskflow.domain.model.WorkflowState;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface WorkflowStateRepository extends JpaRepository<WorkflowState, Long> {

}
