package com.passageai.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.passageai.model.SavedScholarship;

@Repository
public interface SavedScholarshipRepository
        extends JpaRepository<SavedScholarship, SavedScholarship.SavedScholarshipId> {

    List<SavedScholarship> findByUserId(UUID userId);

    boolean existsByUserIdAndScholarshipId(UUID userId, UUID scholarshipId);

    @Modifying
    @Query("DELETE FROM SavedScholarship ss WHERE ss.userId = :uid AND ss.scholarshipId = :sid")
    void deleteByUserIdAndScholarshipId(@Param("uid") UUID userId, @Param("sid") UUID scholarshipId);

    /** Return just the scholarship IDs saved by a user (for fast lookup). */
    @Query("SELECT ss.scholarshipId FROM SavedScholarship ss WHERE ss.userId = :uid")
    List<UUID> findScholarshipIdsByUserId(@Param("uid") UUID userId);
}
