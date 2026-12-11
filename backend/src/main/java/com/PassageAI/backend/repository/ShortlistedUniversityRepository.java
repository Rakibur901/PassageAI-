package com.PassageAI.backend.repository;

import com.PassageAI.backend.entity.ShortlistedUniversity;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ShortlistedUniversityRepository
        extends JpaRepository<ShortlistedUniversity, UUID> {

    @EntityGraph(attributePaths = "university")
    List<ShortlistedUniversity> findByProfileIdOrderByCreatedAtDesc(UUID profileId);

    Optional<ShortlistedUniversity> findByProfileIdAndUniversityId(UUID profileId,
                                                                   UUID universityId);

    /**
     * Atomic, idempotent insert: a duplicate pair is ignored instead of failing
     * the request when two tabs add the same university at once.
     */
    @Modifying
    @Query(value = """
            insert into {h-schema}university_shortlist (id, profile_id, university_id)
            values (:id, :profileId, :universityId)
            on conflict (profile_id, university_id) do nothing
            """, nativeQuery = true)
    void insertIfMissing(@Param("id") UUID id,
                         @Param("profileId") UUID profileId,
                         @Param("universityId") UUID universityId);
}
