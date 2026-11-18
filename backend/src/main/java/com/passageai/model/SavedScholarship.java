package com.passageai.model;

import java.io.Serializable;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(name = "saved_scholarships")
@IdClass(SavedScholarship.SavedScholarshipId.class)
public class SavedScholarship {

    @Id
    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Id
    @Column(name = "scholarship_id", nullable = false)
    private UUID scholarshipId;

    @Column(name = "saved_at", nullable = false, updatable = false)
    private Instant savedAt;

    @PrePersist
    void prePersist() {
        savedAt = Instant.now();
    }

    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }

    public UUID getScholarshipId() { return scholarshipId; }
    public void setScholarshipId(UUID scholarshipId) { this.scholarshipId = scholarshipId; }

    public Instant getSavedAt() { return savedAt; }

    // ---- Composite PK class ----
    public static class SavedScholarshipId implements Serializable {
        private UUID userId;
        private UUID scholarshipId;

        public SavedScholarshipId() {}

        public SavedScholarshipId(UUID userId, UUID scholarshipId) {
            this.userId = userId;
            this.scholarshipId = scholarshipId;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof SavedScholarshipId that)) return false;
            return Objects.equals(userId, that.userId)
                    && Objects.equals(scholarshipId, that.scholarshipId);
        }

        @Override
        public int hashCode() {
            return Objects.hash(userId, scholarshipId);
        }
    }
}
