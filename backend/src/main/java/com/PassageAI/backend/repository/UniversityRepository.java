package com.PassageAI.backend.repository;

import com.PassageAI.backend.entity.University;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UniversityRepository extends JpaRepository<University, UUID> {

    Page<University> findByNameContainingIgnoreCaseOrCountryContainingIgnoreCase(
            String name, String country, Pageable pageable);
}
