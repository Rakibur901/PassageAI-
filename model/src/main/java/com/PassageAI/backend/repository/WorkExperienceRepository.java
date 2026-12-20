package com.PassageAI.backend.repository;

import com.PassageAI.backend.entity.WorkExperience;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WorkExperienceRepository extends JpaRepository<WorkExperience, UUID> {
}
