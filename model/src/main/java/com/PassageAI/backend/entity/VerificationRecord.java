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
import java.util.UUID;

/** The latest check of one reference record: its result, who did it and when (F24). */
@Entity
@Table(name = "verification_records")
public class VerificationRecord extends BaseEntity {

    @Enumerated(EnumType.STRING)
    @Column(name = "target_type", nullable = false, length = 30)
    private ReferenceDataType targetType;

    @Column(name = "target_id", nullable = false)
    private UUID targetId;

    /** Where the data came from; null when an admin typed it in. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "source_id")
    private ReferenceSource source;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private VerificationStatus status;

    /** Null when the scheduled job made the change. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "verified_by")
    private User verifiedBy;

    @Column(name = "verified_at")
    private Instant verifiedAt;

    @Column(length = 500)
    private String notes;

    protected VerificationRecord() {
        // Required by JPA.
    }

    public VerificationRecord(ReferenceDataType targetType, UUID targetId) {
        this.targetType = targetType;
        this.targetId = targetId;
        this.status = VerificationStatus.PENDING;
    }

    /** Records an admin's check. */
    public void check(VerificationStatus status, User admin, Instant checkedAt, String notes) {
        this.status = status;
        this.verifiedBy = admin;
        this.verifiedAt = checkedAt;
        this.notes = notes;
    }

    /** The last check became too old. Keeps its date so admins see how old it is. */
    public void expire(String notes) {
        this.status = VerificationStatus.OUTDATED;
        this.verifiedBy = null;
        this.notes = notes;
    }

    public void assignSource(ReferenceSource source) {
        this.source = source;
    }

    public ReferenceDataType getTargetType() {
        return targetType;
    }

    public UUID getTargetId() {
        return targetId;
    }

    public ReferenceSource getSource() {
        return source;
    }

    public VerificationStatus getStatus() {
        return status;
    }

    public User getVerifiedBy() {
        return verifiedBy;
    }

    public Instant getVerifiedAt() {
        return verifiedAt;
    }

    public String getNotes() {
        return notes;
    }
}
