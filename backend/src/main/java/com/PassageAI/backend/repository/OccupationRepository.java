package com.PassageAI.backend.repository;

import com.PassageAI.backend.entity.Occupation;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OccupationRepository extends JpaRepository<Occupation, UUID> {

    Page<Occupation> findByTitleContainingIgnoreCaseOrCountryContainingIgnoreCase(
            String title, String country, Pageable pageable);
}
