package com.PassageAI.backend.repository;

import com.PassageAI.backend.entity.Task;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TaskRepository extends JpaRepository<Task, UUID> {

    List<Task> findByApplicationIdOrderByDueDateAscTitleAsc(UUID applicationId);

    /** Ownership is part of the lookup, so another applicant's task is a 404. */
    @EntityGraph(attributePaths = {"application", "application.profile"})
    Optional<Task> findByIdAndApplicationProfileUserId(UUID id, UUID userId);
}
