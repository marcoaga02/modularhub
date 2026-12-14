package com.marcoaga02.modularhub.modules.taskflow.domain.repository;

import com.marcoaga02.modularhub.modules.taskflow.domain.model.Project;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ProjectRepository extends JpaRepository<Project, Long>, JpaSpecificationExecutor<Project> {

    Optional<Project> findByUuidAndDeletedOnIsNull(String uuid);

    boolean existsByCode(String code);

    boolean existsByNameIgnoreCaseAndDeletedOnIsNull(String name);

    boolean existsByNameIgnoreCaseAndDeletedOnIsNullAndUuidNot(String name, String uuid);

}
