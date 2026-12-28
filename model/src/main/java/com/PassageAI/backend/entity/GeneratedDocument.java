package com.PassageAI.backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;

/**
 * One generated document version (F11). Every generation creates a new row
 * with the next version for the applicant profile and document type, so the
 * applicant keeps the full history and can edit or finalise a draft.
 */
@Entity
@Table(name = "generated_documents")
public class GeneratedDocument extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "profile_id", nullable = false)
    private ApplicantProfile profile;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "application_id")
    private Application application;

    @Enumerated(EnumType.STRING)
    @Column(name = "doc_type", nullable = false, length = 30)
    private GeneratedDocType docType;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String inputs;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    @Column(nullable = false)
    private int version;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private GenerationStatus status;

    @Column(name = "generated_at", nullable = false)
    private Instant generatedAt;

    protected GeneratedDocument() {
        // Required by JPA.
    }

    public GeneratedDocument(ApplicantProfile profile, Application application,
                             GeneratedDocType docType, String inputs, String content,
                             int version, GenerationStatus status, Instant generatedAt) {
        this.profile = profile;
        this.application = application;
        this.docType = docType;
        this.inputs = inputs;
        this.content = content;
        this.version = version;
        this.status = status;
        this.generatedAt = generatedAt;
    }

    /** Trims and stores new content when provided, and applies an optional status change. */
    public void updateContent(String content, GenerationStatus status) {
        if (content != null) {
            String trimmed = content.trim();
            if (trimmed.isEmpty()) {
                throw new IllegalArgumentException("Content cannot be blank");
            }
            this.content = trimmed;
        }
        if (status != null) {
            this.status = status;
        }
    }

    public ApplicantProfile getProfile() {
        return profile;
    }

    public Application getApplication() {
        return application;
    }

    public GeneratedDocType getDocType() {
        return docType;
    }

    public String getInputs() {
        return inputs;
    }

    public String getContent() {
        return content;
    }

    public int getVersion() {
        return version;
    }

    public GenerationStatus getStatus() {
        return status;
    }

    public Instant getGeneratedAt() {
        return generatedAt;
    }
}
