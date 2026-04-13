package internal.task.Repository;

import internal.task.Entity.Task;
import internal.task.Enums.Status;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

/**
 * Spring Data repository for {@link internal.task.Entity.Task}. Includes a custom JPQL query for optional
 * filters (status / assignee) on list endpoints.
 */
public interface TaskRepository extends JpaRepository<Task, UUID> {

    List<Task> findByProjectId(UUID projectId);

    List<Task> findByAssigneeId(UUID assigneeId);

    List<Task> findByProjectIdAndStatus(UUID projectId, Status status);

    List<Task> findByProjectIdAndAssigneeId(UUID projectId, UUID assigneeId);

    /**
     * Optional filters: when {@code status} or {@code assigneeId} is null, that predicate is not applied.
     * Otherwise filters tasks in the project by status and/or assignee.
     */
    @Query("SELECT t FROM Task t WHERE t.projectId = :projectId "
         + "AND (:status IS NULL OR t.status = :status) "
         + "AND (:assigneeId IS NULL OR t.assigneeId = :assigneeId)")
    List<Task> findByProjectAndFilters(@Param("projectId") UUID projectId,
                                       @Param("status") Status status,
                                       @Param("assigneeId") UUID assigneeId);

    @Query("SELECT t FROM Task t WHERE t.projectId = :projectId "
            + "AND (:status IS NULL OR t.status = :status) "
            + "AND (:assigneeId IS NULL OR t.assigneeId = :assigneeId)")
    Page<Task> pageByProjectAndFilters(@Param("projectId") UUID projectId,
                                       @Param("status") Status status,
                                       @Param("assigneeId") UUID assigneeId,
                                       Pageable pageable);

    @Query("SELECT t.status, COUNT(t) FROM Task t WHERE t.projectId = :projectId GROUP BY t.status")
    List<Object[]> countTasksGroupedByStatus(@Param("projectId") UUID projectId);

    @Query("SELECT t.assigneeId, COUNT(t) FROM Task t WHERE t.projectId = :projectId GROUP BY t.assigneeId")
    List<Object[]> countTasksGroupedByAssignee(@Param("projectId") UUID projectId);
}
