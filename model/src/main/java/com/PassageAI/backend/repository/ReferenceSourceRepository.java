package com.PassageAI.backend.repository;

import com.PassageAI.backend.entity.ReferenceSource;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReferenceSourceRepository extends JpaRepository<ReferenceSource, UUID> {
}
