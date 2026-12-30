package com.PassageAI.backend.repository;

import com.PassageAI.backend.entity.Task;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TaskRepository extends JpaRepository<Task, UUID> {

    List<Task> findByApplicationIdOrderByDueDateAscTitleAsc(UUID applicationId);

    /** Ownership is part of the lookup, so another applicant's task is a 404. */
    @EntityGraph(attributePaths = {"application", "application.profile"})
    Optional<Task> findByIdAndApplicationProfileUserId(UUID id, UUID userId);

    /**
     * Unfinished tasks of open applications due on or before {@code dueBy}, with the owning user
     * fetched in the same query so the reminder job avoids an N+1.
     */
    @Query("""
            select t from Task t
            join fetch t.application a
            join fetch a.profile p
            join fetch p.user
            where t.status <> com.PassageAI.backend.entity.TaskStatus.DONE
              and t.dueDate <= :dueBy
              and a.status not in (
                  com.PassageAI.backend.entity.ApplicationStatus.COMPLETED,
                  com.PassageAI.backend.entity.ApplicationStatus.REJECTED)
            order by t.dueDate asc, t.title asc
            """)
    List<Task> findUnfinishedDueBy(@Param("dueBy") LocalDate dueBy);

    /**
     * Unfinished tasks of open applications for a single applicant due on or before {@code dueBy}.
     */
    @Query("""
            select t from Task t
            join fetch t.application a
            join fetch a.university
            join fetch a.profile p
            where p.user.id = :userId
              and t.status <> com.PassageAI.backend.entity.TaskStatus.DONE
              and t.dueDate <= :dueBy
              and a.status not in (
                  com.PassageAI.backend.entity.ApplicationStatus.COMPLETED,
                  com.PassageAI.backend.entity.ApplicationStatus.REJECTED)
            order by t.dueDate asc, t.title asc
            """)
    List<Task> findUpcomingByUserId(@Param("userId") UUID userId, @Param("dueBy") LocalDate dueBy);
}
