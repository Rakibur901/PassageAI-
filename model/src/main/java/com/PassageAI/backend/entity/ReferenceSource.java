package com.PassageAI.backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Duration;
import java.time.Instant;

/** An external JSON feed of reference records (F23). */
@Entity
@Table(name = "reference_sources")
public class ReferenceSource extends BaseEntity {

    private static final int MAX_ERROR_LENGTH = 500;

    @Column(nullable = false, length = 160)
    private String name;

    @Column(nullable = false, length = 500)
    private String url;

    @Enumerated(EnumType.STRING)
    @Column(name = "data_type", nullable = false, length = 30)
    private ReferenceDataType dataType;

    @Column(name = "refresh_interval_days", nullable = false)
    private int refreshIntervalDays;

    @Column(name = "last_retrieved_at")
    private Instant lastRetrievedAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SourceStatus status;

    @Column(name = "last_error", length = MAX_ERROR_LENGTH)
    private String lastError;

    protected ReferenceSource() {
        // Required by JPA.
    }

    public ReferenceSource(String name, String url, ReferenceDataType dataType,
                           int refreshIntervalDays, boolean paused) {
        updateDetails(name, url, dataType, refreshIntervalDays, paused);
    }

    public void updateDetails(String name, String url, ReferenceDataType dataType,
                              int refreshIntervalDays, boolean paused) {
        this.name = name;
        this.url = url;
        this.dataType = dataType;
        this.refreshIntervalDays = refreshIntervalDays;
        this.status = paused ? SourceStatus.PAUSED : SourceStatus.ACTIVE;
        this.lastError = null;
    }

    /** A paused source stays paused after a manual collection. */
    public void markRetrieved(Instant retrievedAt) {
        this.lastRetrievedAt = retrievedAt;
        this.lastError = null;
        if (status == SourceStatus.FAILED) {
            this.status = SourceStatus.ACTIVE;
        }
    }

    public void markFailed(String error) {
        this.lastError = error.length() > MAX_ERROR_LENGTH
                ? error.substring(0, MAX_ERROR_LENGTH) : error;
        if (status == SourceStatus.ACTIVE) {
            this.status = SourceStatus.FAILED;
        }
    }

    public boolean isDueForRefresh(Instant now) {
        if (status == SourceStatus.PAUSED) {
            return false;
        }
        return lastRetrievedAt == null
                || !lastRetrievedAt.plus(Duration.ofDays(refreshIntervalDays)).isAfter(now);
    }

    public String getName() {
        return name;
    }

    public String getUrl() {
        return url;
    }

    public ReferenceDataType getDataType() {
        return dataType;
    }

    public int getRefreshIntervalDays() {
        return refreshIntervalDays;
    }

    public Instant getLastRetrievedAt() {
        return lastRetrievedAt;
    }

    public SourceStatus getStatus() {
        return status;
    }

    public String getLastError() {
        return lastError;
    }
}
