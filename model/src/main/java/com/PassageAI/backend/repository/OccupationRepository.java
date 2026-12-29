package com.PassageAI.backend.repository;

import com.PassageAI.backend.entity.DegreeLevel;
import com.PassageAI.backend.entity.DemandLevel;
import com.PassageAI.backend.entity.Occupation;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OccupationRepository extends JpaRepository<Occupation, UUID> {

    Page<Occupation> findByTitleContainingIgnoreCaseOrCountryContainingIgnoreCase(
            String title, String country, Pageable pageable);

    /**
     * Applicant-facing search. Every filter is optional; {@code qualifications}
     * is always a non-empty list (the caller expands "I have a bachelor" into
     * every level at or below it).
     */
    @Query("""
            select o from Occupation o
            where (:q is null
                   or lower(o.title) like lower(concat('%', cast(:q as string), '%'))
                   or lower(o.code) like lower(concat('%', cast(:q as string), '%'))
                   or lower(o.description) like lower(concat('%', cast(:q as string), '%')))
              and (:country is null or lower(o.country) = lower(cast(:country as string)))
              and (:demandLevel is null or o.demandLevel = :demandLevel)
              and o.minQualification in :qualifications
              and (:skill is null or exists (
                    select 1 from Occupation skillOwner join skillOwner.requiredSkills requiredSkill
                    where skillOwner.id = o.id and lower(requiredSkill) = lower(cast(:skill as string))))
            """)
    Page<Occupation> search(@Param("q") String q,
                            @Param("skill") String skill,
                            @Param("country") String country,
                            @Param("demandLevel") DemandLevel demandLevel,
                            @Param("qualifications") Collection<DegreeLevel> qualifications,
                            Pageable pageable);

    @Query("select distinct skill from Occupation o join o.requiredSkills skill order by skill")
    List<String> findDistinctSkills();

    @Query("select distinct o.country from Occupation o order by o.country")
    List<String> findDistinctCountries();

    /** Matches a collected record to the live one by its natural key (F23). */
    Optional<Occupation> findFirstByTitleIgnoreCaseAndCountryIgnoreCase(
            String title, String country);
}
