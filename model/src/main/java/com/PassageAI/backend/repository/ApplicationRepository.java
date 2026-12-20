package com.PassageAI.backend.repository;

import com.PassageAI.backend.entity.Application;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ApplicationRepository extends JpaRepository<Application, UUID> {

    @EntityGraph(attributePaths = {"university", "program"})
    Page<Application> findByProfileId(UUID profileId, Pageable pageable);

    /** Ownership is part of the lookup, so another applicant's id is a 404. */
    @EntityGraph(attributePaths = {"university", "program", "timeline", "tasks"})
    Optional<Application> findByIdAndProfileId(UUID id, UUID profileId);
}
