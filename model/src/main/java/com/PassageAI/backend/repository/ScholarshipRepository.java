package com.PassageAI.backend.repository;

import com.PassageAI.backend.entity.DegreeLevel;
import com.PassageAI.backend.entity.FundingType;
import com.PassageAI.backend.entity.Scholarship;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ScholarshipRepository extends JpaRepository<Scholarship, UUID> {

    @Override
    @EntityGraph(attributePaths = "university")
    Page<Scholarship> findAll(Pageable pageable);

    @EntityGraph(attributePaths = "university")
    Page<Scholarship> findByNameContainingIgnoreCaseOrProviderContainingIgnoreCase(
            String name, String provider, Pageable pageable);

    /**
     * Applicant-facing search. Every filter is optional, and the free-text
     * eligibility column is searchable because admins write it for humans.
     */
    @EntityGraph(attributePaths = "university")
    @Query("""
            select s from Scholarship s
            where (:q is null
                   or lower(s.name) like lower(concat('%', cast(:q as string), '%'))
                   or lower(s.provider) like lower(concat('%', cast(:q as string), '%'))
                   or lower(s.country) like lower(concat('%', cast(:q as string), '%'))
                   or lower(s.eligibility) like lower(concat('%', cast(:q as string), '%')))
              and (:country is null or lower(s.country) = lower(cast(:country as string)))
              and (:fundingType is null or s.fundingType = :fundingType)
              and (:degreeLevel is null or s.degreeLevel = :degreeLevel)
              and s.deadline <= :deadlineBefore
              and (:openOnly = false or s.deadline >= :today)
            """)
    Page<Scholarship> search(@Param("q") String q,
                             @Param("country") String country,
                             @Param("fundingType") FundingType fundingType,
                             @Param("degreeLevel") DegreeLevel degreeLevel,
                             @Param("deadlineBefore") LocalDate deadlineBefore,
                             @Param("openOnly") boolean openOnly,
                             @Param("today") LocalDate today,
                             Pageable pageable);

    @Query("select distinct s.country from Scholarship s order by s.country")
    List<String> findDistinctCountries();

    @Query("select distinct s.provider from Scholarship s order by s.provider")
    List<String> findDistinctProviders();

    /** Matches a collected record to the live one by its natural key (F23). */
    Optional<Scholarship> findFirstByNameIgnoreCaseAndProviderIgnoreCase(
            String name, String provider);
}
