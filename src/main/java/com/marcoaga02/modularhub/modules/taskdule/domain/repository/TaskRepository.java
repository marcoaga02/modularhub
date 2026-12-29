package com.marcoaga02.modularhub.modules.taskdule.domain.repository;

import com.marcoaga02.modularhub.core.domain.model.User;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.Project;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.Task;
import com.marcoaga02.modularhub.modules.taskdule.domain.model.WorkflowState;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TaskRepository extends JpaRepository<Task, Long>, JpaSpecificationExecutor<Task> {

    @Query("select max(t.rank) from Task t where t.project = :project")
    Optional<String> findLastRank(Project project);

    @Query("select min(t.rank) from Task t where t.project = :project")
    Optional<String> findFirstRank(Project project);

    @Query("select min(t.rank) from Task t where t.project = :project and t.rank > :rank")
    Optional<String> findNextRank(Project project, String rank);

    @Override
    @EntityGraph(attributePaths = {"project", "state", "assignee", "assignee.preferences"})
    List<Task> findAll(Specification<Task> specification, Sort sort);

    @EntityGraph(attributePaths = {"project", "state"})
    List<Task> findByProjectOrderByRank(Project project);

    Optional<Task> findByProjectAndUuidAndDeletedOnIsNull(Project project, String uuid);

    boolean existsByStateAndDeletedOnIsNull(WorkflowState state);

    long countByProjectAndDeletedOnIsNull(Project project);

    long countByStateAndDeletedOnIsNull(WorkflowState state);

    @Query("""
            select t.state.uuid, count(t)
            from Task t
            where t.project = :project
              and t.deletedOn is null
            group by t.state.uuid
            """)
    List<StateTaskCount> countTasksByState(Project project);

    @Modifying(flushAutomatically = true)
    @Query("update Task t set t.rank = :rank where t = :task")
    void updateRank(Task task, String rank);

    @Modifying(flushAutomatically = true)
    @Query("update Task t set t.state = :target where t.state = :source")
    void moveToState(WorkflowState source, WorkflowState target);

    @Modifying(flushAutomatically = true)
    @Query("update Task t set t.assignee = null where t.project = :project and t.assignee = :user")
    void unassign(Project project, User user);

    @Modifying(flushAutomatically = true)
    @Query("update Task t set t.assignee = null where t.assignee = :user")
    void unassignFromAllProjects(User user);

}
