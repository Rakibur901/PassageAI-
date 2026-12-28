package com.PassageAI.backend.repository;

import com.PassageAI.backend.entity.DegreeLevel;
import com.PassageAI.backend.entity.University;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UniversityRepository extends JpaRepository<University, UUID> {

    Page<University> findByNameContainingIgnoreCaseOrCountryContainingIgnoreCase(
            String name, String country, Pageable pageable);

    boolean existsByIdAndActiveTrue(UUID id);

    /**
     * Applicant-facing search. Every filter is optional. Programme filters use
     * {@code exists} so a university appears once no matter how many programmes
     * match, and inactive universities stay hidden.
     */
    @Query("""
            select u from University u
            where u.active = true
              and (:q is null
                   or lower(u.name) like lower(concat('%', cast(:q as string), '%'))
                   or lower(u.city) like lower(concat('%', cast(:q as string), '%'))
                   or lower(u.country) like lower(concat('%', cast(:q as string), '%'))
                   or lower(u.description) like lower(concat('%', cast(:q as string), '%')))
              and (:country is null or lower(u.country) = lower(cast(:country as string)))
              and (:city is null or lower(u.city) = lower(cast(:city as string)))
              and (:program is null or exists (
                    select 1 from Program p
                    where p.university = u
                      and (lower(p.name) like lower(concat('%', cast(:program as string), '%'))
                           or lower(p.field) like lower(concat('%', cast(:program as string), '%')))))
              and (:degreeLevel is null or exists (
                    select 1 from Program p
                    where p.university = u and p.degreeLevel = :degreeLevel))
              and (:maxTuition is null or exists (
                    select 1 from Program p
                    where p.university = u
                      and p.currency = :currency
                      and p.tuitionPerYear <= :maxTuition))
            """)
    Page<University> search(@Param("q") String q,
                            @Param("country") String country,
                            @Param("city") String city,
                            @Param("program") String program,
                            @Param("degreeLevel") DegreeLevel degreeLevel,
                            @Param("maxTuition") BigDecimal maxTuition,
                            @Param("currency") String currency,
                            Pageable pageable);

    @Query("select distinct u.country from University u where u.active = true order by u.country")
    List<String> findDistinctCountries();

    @Query("select distinct u.city from University u where u.active = true order by u.city")
    List<String> findDistinctCities();

    @Query("""
            select distinct p.field from Program p
            where p.university.active = true
            order by p.field
            """)
    List<String> findDistinctProgramFields();

    /** Matches a collected record to the live one by its natural key (F23). */
    Optional<University> findFirstByNameIgnoreCaseAndCountryIgnoreCase(
            String name, String country);
}
