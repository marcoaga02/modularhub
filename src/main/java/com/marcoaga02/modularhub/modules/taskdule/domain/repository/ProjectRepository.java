package com.marcoaga02.modularhub.modules.taskdule.domain.repository;

import com.marcoaga02.modularhub.modules.taskdule.domain.model.Project;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ProjectRepository extends JpaRepository<Project, Long>, JpaSpecificationExecutor<Project> {

    Optional<Project> findByUuidAndDeletedOnIsNull(String uuid);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Project> findWithLockByUuidAndDeletedOnIsNull(String uuid);

    boolean existsByCode(String code);

    boolean existsByNameIgnoreCaseAndDeletedOnIsNull(String name);

    boolean existsByNameIgnoreCaseAndDeletedOnIsNullAndUuidNot(String name, String uuid);

}
