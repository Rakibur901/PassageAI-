package com.passageai.model;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "reference_sources")
public class ReferenceSource extends RecordTimestamps {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "base_url", nullable = false, unique = true, columnDefinition = "text")
    private String baseUrl;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(nullable = false, length = 200)
    private String organization;

    @Column(name = "source_type", nullable = false, length = 40)
    private String sourceType;

    @Column(name = "terms_checked_at")
    private Instant termsCheckedAt;

    @Column(name = "allowed_for_collection", nullable = false)
    private boolean allowedForCollection;

    @Column(name = "review_interval_days", nullable = false)
    private int reviewIntervalDays;

    @Column(nullable = false)
    private boolean active;

    // Null only for system-created, explicitly unverified demo fixtures.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by")
    private User createdBy;

    protected ReferenceSource() {}
}
