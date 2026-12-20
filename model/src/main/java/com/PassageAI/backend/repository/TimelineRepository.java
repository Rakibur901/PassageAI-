package com.PassageAI.backend.repository;

import com.PassageAI.backend.entity.Timeline;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TimelineRepository extends JpaRepository<Timeline, UUID> {

    Optional<Timeline> findByApplicationId(UUID applicationId);
}
