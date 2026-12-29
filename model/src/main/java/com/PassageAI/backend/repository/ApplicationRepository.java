package com.PassageAI.backend.repository;

import com.PassageAI.backend.entity.Application;
import com.PassageAI.backend.entity.ApplicationStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ApplicationRepository extends JpaRepository<Application, UUID> {

    /** Tasks load in batches: fetching them here would page in memory. */
    @EntityGraph(attributePaths = {"university", "program", "timeline"})
    Page<Application> findByProfileId(UUID profileId, Pageable pageable);

    /** Ownership is part of the lookup, so another applicant's id is a 404. */
    @EntityGraph(attributePaths = {"university", "program", "timeline", "tasks"})
    Optional<Application> findByIdAndProfileId(UUID id, UUID profileId);

    /** Row counts per status for F22. Statuses without rows are left out. */
    @Query("select r.status as status, count(r) as total from Application r group by r.status")
    List<StatusCount> countByStatus();

    interface StatusCount {
        ApplicationStatus getStatus();

        long getTotal();
    }
}
