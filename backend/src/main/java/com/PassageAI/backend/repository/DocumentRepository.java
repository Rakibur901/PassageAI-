package com.PassageAI.backend.repository;

import com.PassageAI.backend.entity.Document;
import com.PassageAI.backend.entity.DocumentType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DocumentRepository extends JpaRepository<Document, UUID> {

    Page<Document> findByOwnerId(UUID ownerId, Pageable pageable);

    Page<Document> findByOwnerIdAndType(UUID ownerId, DocumentType type, Pageable pageable);

    /** Ownership is part of the lookup so another applicant's id is a 404. */
    Optional<Document> findByIdAndOwnerId(UUID id, UUID ownerId);

    /** Every document of one applicant for the F10 checklist. */
    List<Document> findByOwnerIdOrderByCreatedAtDesc(UUID ownerId);
}
