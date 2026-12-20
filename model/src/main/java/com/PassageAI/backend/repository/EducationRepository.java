package com.PassageAI.backend.repository;

import com.PassageAI.backend.entity.Education;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EducationRepository extends JpaRepository<Education, UUID> {
}
