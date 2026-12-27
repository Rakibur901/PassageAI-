package com.PassageAI.backend.repository;

import com.PassageAI.backend.entity.InterviewSession;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InterviewSessionRepository
        extends JpaRepository<InterviewSession, UUID> {

    /** Ownership is part of the lookup, so another applicant's id is a 404. */
    @EntityGraph(attributePaths = {"application", "application.university",
            "application.program", "messages"})
    Optional<InterviewSession> findByIdAndApplicationProfileUserId(
            UUID id, UUID userId);

    Page<InterviewSession> findByApplicationIdAndApplicationProfileUserIdOrderByStartedAtDesc(
            UUID applicationId, UUID userId, Pageable pageable);
}
