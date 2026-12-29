package com.PassageAI.backend.repository;

import com.PassageAI.backend.entity.CollectedUpdate;
import com.PassageAI.backend.entity.CollectedUpdateStatus;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CollectedUpdateRepository extends JpaRepository<CollectedUpdate, UUID> {

    @EntityGraph(attributePaths = "source")
    Page<CollectedUpdate> findByStatus(CollectedUpdateStatus status, Pageable pageable);

    /** The last decision about one record of a source, or the update still waiting. */
    Optional<CollectedUpdate> findFirstBySourceIdAndRecordKeyOrderByCreatedAtDesc(
            UUID sourceId, String recordKey);

    long countBySourceIdAndStatus(UUID sourceId, CollectedUpdateStatus status);
}
