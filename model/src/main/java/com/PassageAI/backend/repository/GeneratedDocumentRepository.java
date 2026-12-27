package com.PassageAI.backend.repository;

import com.PassageAI.backend.entity.GeneratedDocType;
import com.PassageAI.backend.entity.GeneratedDocument;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GeneratedDocumentRepository extends JpaRepository<GeneratedDocument, UUID> {

    @EntityGraph(attributePaths = {"application", "application.university", "application.program"})
    Page<GeneratedDocument> findByProfileId(UUID profileId, Pageable pageable);

    @EntityGraph(attributePaths = {"application", "application.university", "application.program"})
    Page<GeneratedDocument> findByProfileIdAndDocType(UUID profileId,
                                                      GeneratedDocType docType,
                                                      Pageable pageable);

    @EntityGraph(attributePaths = {"application", "application.university", "application.program"})
    Page<GeneratedDocument> findByProfileIdAndApplicationId(UUID profileId,
                                                            UUID applicationId,
                                                            Pageable pageable);

    @EntityGraph(attributePaths = {"application", "application.university", "application.program"})
    Page<GeneratedDocument> findByProfileIdAndDocTypeAndApplicationId(
            UUID profileId, GeneratedDocType docType, UUID applicationId, Pageable pageable);

    /** Ownership is part of the lookup, so another applicant's id is a 404. */
    @EntityGraph(attributePaths = {"application", "application.university", "application.program"})
    Optional<GeneratedDocument> findByIdAndProfileId(UUID id, UUID profileId);

    /** Used to compute the next version for one profile and document type. */
    Optional<GeneratedDocument> findFirstByProfileIdAndDocTypeOrderByVersionDesc(
            UUID profileId, GeneratedDocType docType);
}
