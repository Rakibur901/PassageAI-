package com.PassageAI.backend.repository;

import com.PassageAI.backend.entity.ReferenceDataType;
import com.PassageAI.backend.entity.VerificationRecord;
import com.PassageAI.backend.entity.VerificationStatus;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface VerificationRecordRepository extends JpaRepository<VerificationRecord, UUID> {

    Optional<VerificationRecord> findByTargetTypeAndTargetId(
            ReferenceDataType targetType, UUID targetId);

    @EntityGraph(attributePaths = {"source", "verifiedBy"})
    List<VerificationRecord> findByTargetTypeAndTargetIdIn(
            ReferenceDataType targetType, Collection<UUID> targetIds);

    List<VerificationRecord> findByStatusAndVerifiedAtBefore(
            VerificationStatus status, Instant verifiedAt);

    void deleteByTargetTypeAndTargetId(ReferenceDataType targetType, UUID targetId);

    /** Row counts per status for F22. Statuses without rows are left out. */
    @Query("select r.status as status, count(r) as total from VerificationRecord r group by r.status")
    List<StatusCount> countByStatus();

    interface StatusCount {
        VerificationStatus getStatus();

        long getTotal();
    }
}
