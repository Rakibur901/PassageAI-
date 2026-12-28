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

/**
 * A new or changed record from a source, waiting for an admin (F23).
 * {@code payload} holds only the fields the source sent, so approving it does
 * not undo edits an admin made to other fields in the meantime.
 */
@Entity
@Table(name = "collected_updates")
public class CollectedUpdate extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "source_id", nullable = false)
    private ReferenceSource source;

    /** Natural key of the record, for example {@code name|country} in lower case. */
    @Column(name = "record_key", nullable = false, length = 400)
    private String recordKey;

    @Column(nullable = false, length = 400)
    private String label;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String payload;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CollectedUpdateStatus status;

    /** The live record, set when the update is approved. */
    @Column(name = "target_id")
    private UUID targetId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reviewed_by")
    private User reviewedBy;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    protected CollectedUpdate() {
        // Required by JPA.
    }

    public CollectedUpdate(ReferenceSource source, String recordKey, String label,
                           String payload) {
        this.source = source;
        this.recordKey = recordKey;
        this.status = CollectedUpdateStatus.PENDING;
        refresh(label, payload);
    }

    public void refresh(String label, String payload) {
        this.label = label;
        this.payload = payload;
    }

    public void approve(UUID targetId, User reviewer, Instant reviewedAt) {
        this.targetId = targetId;
        review(CollectedUpdateStatus.APPROVED, reviewer, reviewedAt);
    }

    public void reject(User reviewer, Instant reviewedAt) {
        review(CollectedUpdateStatus.REJECTED, reviewer, reviewedAt);
    }

    private void review(CollectedUpdateStatus status, User reviewer, Instant reviewedAt) {
        this.status = status;
        this.reviewedBy = reviewer;
        this.reviewedAt = reviewedAt;
    }

    public ReferenceSource getSource() {
        return source;
    }

    public String getRecordKey() {
        return recordKey;
    }

    public String getLabel() {
        return label;
    }

    public String getPayload() {
        return payload;
    }

    public CollectedUpdateStatus getStatus() {
        return status;
    }

    public UUID getTargetId() {
        return targetId;
    }

    public User getReviewedBy() {
        return reviewedBy;
    }

    public Instant getReviewedAt() {
        return reviewedAt;
    }
}
