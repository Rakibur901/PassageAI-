package com.PassageAI.backend.repository;

import com.PassageAI.backend.entity.ShortlistedScholarship;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ShortlistedScholarshipRepository
        extends JpaRepository<ShortlistedScholarship, UUID> {

    @EntityGraph(attributePaths = {"scholarship", "scholarship.university"})
    List<ShortlistedScholarship> findByProfileIdOrderByCreatedAtDesc(UUID profileId);

    Optional<ShortlistedScholarship> findByProfileIdAndScholarshipId(UUID profileId,
                                                                     UUID scholarshipId);

    /**
     * Atomic, idempotent insert: a duplicate pair is ignored instead of failing
     * the request when two tabs add the same scholarship at once.
     */
    @Modifying
    @Query(value = """
            insert into {h-schema}scholarship_shortlist (id, profile_id, scholarship_id)
            values (:id, :profileId, :scholarshipId)
            on conflict (profile_id, scholarship_id) do nothing
            """, nativeQuery = true)
    void insertIfMissing(@Param("id") UUID id,
                         @Param("profileId") UUID profileId,
                         @Param("scholarshipId") UUID scholarshipId);
}
