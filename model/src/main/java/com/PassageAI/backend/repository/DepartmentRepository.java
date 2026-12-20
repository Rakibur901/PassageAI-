package com.PassageAI.backend.repository;

import com.PassageAI.backend.entity.Department;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DepartmentRepository extends JpaRepository<Department, UUID> {

    @Override
    @EntityGraph(attributePaths = "hospital")
    Page<Department> findAll(Pageable pageable);

    @EntityGraph(attributePaths = "hospital")
    Page<Department> findByNameContainingIgnoreCase(String name, Pageable pageable);

    List<Department> findByHospitalIdOrderByNameAsc(UUID hospitalId);

    /** Department counts for the hospitals on one search page. */
    @Query("""
            select d.hospital.id as hospitalId, count(d) as total
            from Department d
            where d.hospital.id in :hospitalIds
            group by d.hospital.id
            """)
    List<DepartmentCount> countByHospitalIds(
            @Param("hospitalIds") Collection<UUID> hospitalIds);

    @Query("select distinct d.name from Department d order by d.name")
    List<String> findDistinctNames();

    interface DepartmentCount {
        UUID getHospitalId();

        long getTotal();
    }
}
