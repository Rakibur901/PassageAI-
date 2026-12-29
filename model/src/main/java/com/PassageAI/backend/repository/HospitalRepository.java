package com.PassageAI.backend.repository;

import com.PassageAI.backend.entity.Hospital;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface HospitalRepository extends JpaRepository<Hospital, UUID> {

    Page<Hospital> findByNameContainingIgnoreCaseOrCityContainingIgnoreCase(
            String name, String city, Pageable pageable);

    /**
     * Applicant-facing hospital search. Department and service filters use
     * {@code exists} so a hospital with several matching departments still
     * appears exactly once.
     */
    @Query("""
            select h from Hospital h
            where (:q is null
                   or lower(h.name) like lower(concat('%', cast(:q as string), '%'))
                   or lower(h.city) like lower(concat('%', cast(:q as string), '%'))
                   or lower(h.country) like lower(concat('%', cast(:q as string), '%'))
                   or lower(h.address) like lower(concat('%', cast(:q as string), '%')))
              and (:country is null or lower(h.country) = lower(cast(:country as string)))
              and (:city is null or lower(h.city) = lower(cast(:city as string)))
              and (:department is null or exists (
                    select 1 from Department d
                    where d.hospital = h
                      and lower(d.name) like lower(concat('%', cast(:department as string), '%'))))
              and (:service is null or exists (
                    select 1 from Department d
                    where d.hospital = h
                      and lower(d.services) like lower(concat('%', cast(:service as string), '%'))))
            """)
    Page<Hospital> search(@Param("q") String q,
                          @Param("country") String country,
                          @Param("city") String city,
                          @Param("department") String department,
                          @Param("service") String service,
                          Pageable pageable);

    @Query("select distinct h.country from Hospital h order by h.country")
    List<String> findDistinctCountries();

    @Query("select distinct h.city from Hospital h order by h.city")
    List<String> findDistinctCities();

    /** Matches a collected record to the live one by its natural key (F23). */
    Optional<Hospital> findFirstByNameIgnoreCaseAndCityIgnoreCase(
            String name, String city);
}
