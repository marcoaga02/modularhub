package com.marcoaga02.modularhub.modules.taskdule.domain.repository;

import com.marcoaga02.modularhub.core.domain.model.User;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.Project;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.ProjectMember;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.ProjectRole;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface ProjectMemberRepository extends JpaRepository<ProjectMember, Long> {

    @Query("select m.role from ProjectMember m where m.project = :project and m.user.identityId = :identityId")
    Optional<ProjectRole> findRole(Project project, String identityId);

    List<ProjectMember> findByProjectInAndUser_IdentityId(Collection<Project> projects, String identityId);

    @Query("""
            select m
            from ProjectMember m
            join fetch m.user u
            left join fetch u.preferences
            where m.project = :project
            order by u.lastname, u.firstname, u.username
            """)
    List<ProjectMember> findMembers(Project project);

    Optional<ProjectMember> findByProjectAndUser_Uuid(Project project, String userUuid);

    boolean existsByProjectAndUser_UuidIn(Project project, Collection<String> userUuids);

    @Query("""
            select count(m) > 0
            from ProjectMember m
            where m.project = :project
              and m <> :member
              and m.role = ADMIN
              and m.user.enabled = true
            """)
    boolean existsAnotherActiveAdmin(Project project, ProjectMember member);

    @Modifying(flushAutomatically = true)
    @Query("delete from ProjectMember m where m.user = :user")
    void deleteByUser(User user);

}
