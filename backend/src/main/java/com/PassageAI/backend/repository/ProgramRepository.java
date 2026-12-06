package com.PassageAI.backend.repository;

import com.PassageAI.backend.entity.Program;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProgramRepository extends JpaRepository<Program, UUID> {

    @Override
    @EntityGraph(attributePaths = "university")
    Page<Program> findAll(Pageable pageable);

    @EntityGraph(attributePaths = "university")
    Page<Program> findByNameContainingIgnoreCaseOrFieldContainingIgnoreCase(
            String name, String field, Pageable pageable);
}
