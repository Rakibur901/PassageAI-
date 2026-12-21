package com.PassageAI.backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

/**
 * One triggered risk category captured in a F14 assessment snapshot. Stored as
 * an element collection row, not an independent entity.
 */
@Embeddable
public class RiskFactor {

    @Column(nullable = false, length = 40)
    private String category;

    @Column(nullable = false, length = 500)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private RiskLevel severity;

    protected RiskFactor() {
        // Required by JPA.
    }

    public RiskFactor(String category, String description, RiskLevel severity) {
        this.category = category;
        this.description = description;
        this.severity = severity;
    }

    public String getCategory() {
        return category;
    }

    public String getDescription() {
        return description;
    }

    public RiskLevel getSeverity() {
        return severity;
    }
}
