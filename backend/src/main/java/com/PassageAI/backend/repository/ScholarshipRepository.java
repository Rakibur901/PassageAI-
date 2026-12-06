package com.PassageAI.backend.repository;

import com.PassageAI.backend.entity.Scholarship;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ScholarshipRepository extends JpaRepository<Scholarship, UUID> {

    @Override
    @EntityGraph(attributePaths = "university")
    Page<Scholarship> findAll(Pageable pageable);

    @EntityGraph(attributePaths = "university")
    Page<Scholarship> findByNameContainingIgnoreCaseOrProviderContainingIgnoreCase(
            String name, String provider, Pageable pageable);
}
