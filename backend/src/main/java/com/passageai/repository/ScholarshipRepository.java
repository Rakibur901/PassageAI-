package com.passageai.repository;

import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.passageai.model.Scholarship;

@Repository
public interface ScholarshipRepository extends JpaRepository<Scholarship, UUID> {

    /**
     * List approved scholarships with optional filters.
     * All filter params are nullable — null means "no filter on that field".
     */
    @Query("""
        SELECT s FROM Scholarship s
        WHERE s.publicationStatus = 'APPROVED'
          AND (:countryId   IS NULL OR s.countryId    = :countryId)
          AND (:level       IS NULL OR s.academicLevel = :level)
          AND (:fundingType IS NULL OR s.fundingType   = :fundingType)
          AND (
              :search IS NULL
              OR LOWER(s.name)     LIKE LOWER(CONCAT('%', :search, '%'))
              OR LOWER(s.provider) LIKE LOWER(CONCAT('%', :search, '%'))
          )
        ORDER BY s.deadline ASC NULLS LAST, s.name ASC
        """)
    Page<Scholarship> findApproved(
            @Param("countryId")   UUID   countryId,
            @Param("level")       String level,
            @Param("fundingType") String fundingType,
            @Param("search")      String search,
            Pageable pageable);

    /** Fetch multiple approved scholarships by ID list (for compare). */
    @Query("""
        SELECT s FROM Scholarship s
        WHERE s.publicationStatus = 'APPROVED'
          AND s.id IN :ids
        """)
    java.util.List<Scholarship> findApprovedByIds(@Param("ids") java.util.List<UUID> ids);
}
