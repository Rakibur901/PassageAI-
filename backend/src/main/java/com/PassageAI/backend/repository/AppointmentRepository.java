package com.PassageAI.backend.repository;

import com.PassageAI.backend.entity.Appointment;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AppointmentRepository extends JpaRepository<Appointment, UUID> {

    /** List for one application the caller already proved they own. */
    @EntityGraph(attributePaths = {"application", "application.university",
            "application.program"})
    Page<Appointment> findByApplicationId(UUID applicationId, Pageable pageable);

    /** Ownership is part of the lookup, so another applicant's id is a 404. */
    @EntityGraph(attributePaths = {"application", "application.university",
            "application.program"})
    Optional<Appointment> findByIdAndApplicationProfileUserId(UUID id, UUID userId);
}
