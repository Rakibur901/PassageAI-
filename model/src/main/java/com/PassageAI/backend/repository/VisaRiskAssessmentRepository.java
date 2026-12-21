package com.PassageAI.backend.repository;

import com.PassageAI.backend.entity.VisaRiskAssessment;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VisaRiskAssessmentRepository
        extends JpaRepository<VisaRiskAssessment, UUID> {

    /** Latest saved run for one application, newest assessment time first. */
    @EntityGraph(attributePaths = {"application.university", "application.program"})
    Optional<VisaRiskAssessment> findFirstByApplicationIdOrderByAssessedAtDesc(
            UUID applicationId);
}
