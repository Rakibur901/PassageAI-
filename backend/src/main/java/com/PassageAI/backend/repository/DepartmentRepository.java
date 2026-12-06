package com.PassageAI.backend.repository;

import com.PassageAI.backend.entity.Department;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DepartmentRepository extends JpaRepository<Department, UUID> {

    @Override
    @EntityGraph(attributePaths = "hospital")
    Page<Department> findAll(Pageable pageable);

    @EntityGraph(attributePaths = "hospital")
    Page<Department> findByNameContainingIgnoreCase(String name, Pageable pageable);
}
