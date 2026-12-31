package com.marcoaga02.modularhub.core.domain.repository;

import com.marcoaga02.modularhub.core.domain.model.Language;
import com.marcoaga02.modularhub.core.domain.model.Role;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface RoleRepository extends JpaRepository<Role, Long> {

    Optional<Role> findByCode(String code);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Role> findWithLockByCode(String code);

    List<Role> findAllByUuidIn(Collection<String> uuids);

    Optional<Role> findByUuid(String uuid);

    boolean existsByCodeIsNull();

    @Query("select r from Role r join r.translations t where t.language = :language and lower(t.name) = lower(:name)")
    Optional<Role> findByTranslatedName(Language language, String name);
}
