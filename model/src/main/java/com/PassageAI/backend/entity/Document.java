package com.PassageAI.backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDate;

/**
 * A file uploaded by an applicant. The binary lives outside the database; only
 * the generated storage key is kept here, never the original path.
 */
@Entity
@Table(name = "documents")
public class Document extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_id", nullable = false)
    private User owner;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private DocumentType type;

    @Column(name = "file_name", nullable = false, length = 255)
    private String fileName;

    @Column(name = "content_type", nullable = false, length = 100)
    private String contentType;

    @Column(name = "size_bytes", nullable = false)
    private long sizeBytes;

    @Column(name = "storage_path", nullable = false, unique = true, length = 500)
    private String storagePath;

    @Column(name = "expiry_date")
    private LocalDate expiryDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "validation_status", nullable = false, length = 20)
    private ValidationStatus validationStatus;

    @Column(name = "validation_notes", columnDefinition = "TEXT")
    private String validationNotes;

    @Column(name = "local_only", nullable = false)
    private boolean localOnly;

    @Column(name = "file_sha256", length = 64)
    private String fileSha256;

    @Column(name = "external_link", length = 500)
    private String externalLink;

    protected Document() {
        // Required by JPA.
    }

    public Document(User owner, DocumentType type, String fileName, String contentType,
                    long sizeBytes, String storagePath, LocalDate expiryDate) {
        this(owner, type, fileName, contentType, sizeBytes, storagePath, expiryDate,
                false, null, null);
    }

    public Document(User owner, DocumentType type, String fileName, String contentType,
                    long sizeBytes, String storagePath, LocalDate expiryDate,
                    boolean localOnly, String fileSha256, String externalLink) {
        this.owner = owner;
        this.contentType = contentType;
        this.sizeBytes = sizeBytes;
        this.storagePath = storagePath;
        this.localOnly = localOnly;
        this.fileSha256 = fileSha256;
        this.externalLink = externalLink;
        this.validationStatus = ValidationStatus.NOT_VALIDATED;
        updateMetadata(fileName, type, expiryDate);
    }

    /**
     * Used by PATCH; {@code null} values keep the current value. Any change makes
     * an earlier validation result stale, so it is reset to {@code NOT_VALIDATED}.
     */
    public void updateMetadata(String fileName, DocumentType type, LocalDate expiryDate) {
        if (fileName != null) {
            this.fileName = fileName;
        }
        if (type != null) {
            this.type = type;
        }
        if (expiryDate != null) {
            this.expiryDate = expiryDate;
        }
        this.validationStatus = ValidationStatus.NOT_VALIDATED;
        this.validationNotes = null;
    }

    public void updateExternalLink(String externalLink) {
        this.externalLink = externalLink;
    }

    /** Filled in by F10; kept on the entity so the status survives re-uploads. */
    public void markValidation(ValidationStatus status, String notes) {
        this.validationStatus = status;
        this.validationNotes = notes;
    }

    public boolean isExpired() {
        return isExpired(LocalDate.now());
    }

    /** Deterministic form used by validation, which injects a clock. */
    public boolean isExpired(LocalDate today) {
        return expiryDate != null && expiryDate.isBefore(today);
    }

    public User getOwner() {
        return owner;
    }

    public DocumentType getType() {
        return type;
    }

    public String getFileName() {
        return fileName;
    }

    public String getContentType() {
        return contentType;
    }

    public long getSizeBytes() {
        return sizeBytes;
    }

    public String getStoragePath() {
        return storagePath;
    }

    public LocalDate getExpiryDate() {
        return expiryDate;
    }

    public ValidationStatus getValidationStatus() {
        return validationStatus;
    }

    public String getValidationNotes() {
        return validationNotes;
    }

    public boolean isLocalOnly() {
        return localOnly;
    }

    public String getFileSha256() {
        return fileSha256;
    }

    public String getExternalLink() {
        return externalLink;
    }
}
