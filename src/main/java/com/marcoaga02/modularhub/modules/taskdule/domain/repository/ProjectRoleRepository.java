package com.marcoaga02.modularhub.modules.taskdule.domain.repository;

import com.marcoaga02.modularhub.core.domain.model.Language;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.ProjectRole;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ProjectRoleRepository extends JpaRepository<ProjectRole, Long> {

    Optional<ProjectRole> findByUuid(String uuid);

    Optional<ProjectRole> findByCode(String code);

    boolean existsByCode(String code);

    @Query("""
            select r
            from ProjectRole r
            join r.translations t
            where t.language = :language and lower(t.name) = lower(:name)
            """)
    Optional<ProjectRole> findByTranslatedName(Language language, String name);

}
