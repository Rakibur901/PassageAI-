package com.PassageAI.backend.repository;

import com.PassageAI.backend.entity.FinancialPlan;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FinancialPlanRepository extends JpaRepository<FinancialPlan, UUID> {

    @EntityGraph(attributePaths = {"application", "application.university", "application.program"})
    Optional<FinancialPlan> findByApplicationId(UUID applicationId);
}
