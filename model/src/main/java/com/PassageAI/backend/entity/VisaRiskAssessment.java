package com.PassageAI.backend.entity;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Saved result of one F14 visa risk run. Each run is a new row so the applicant
 * keeps a history; the latest row for an application is shown on the page.
 */
@Entity
@Table(name = "visa_risk_assessments")
public class VisaRiskAssessment extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "application_id", nullable = false)
    private Application application;

    @Column(name = "risk_score", nullable = false)
    private int riskScore;

    @Enumerated(EnumType.STRING)
    @Column(name = "risk_level", nullable = false, length = 10)
    private RiskLevel riskLevel;

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "visa_risk_assessment_factors",
            joinColumns = @JoinColumn(name = "assessment_id"))
    @OrderColumn(name = "position")
    private List<RiskFactor> riskFactors = new ArrayList<>();

    @Column(nullable = false, columnDefinition = "TEXT")
    private String recommendations;

    @Column(name = "assessed_at", nullable = false)
    private Instant assessedAt;

    protected VisaRiskAssessment() {
        // Required by JPA.
    }

    public VisaRiskAssessment(Application application, int riskScore,
                              RiskLevel riskLevel, List<RiskFactor> riskFactors,
                              String recommendations, Instant assessedAt) {
        this.application = application;
        this.riskScore = riskScore;
        this.riskLevel = riskLevel;
        this.riskFactors = riskFactors == null
                ? new ArrayList<>()
                : new ArrayList<>(riskFactors);
        this.recommendations = recommendations;
        this.assessedAt = assessedAt;
    }

    public Application getApplication() {
        return application;
    }

    public int getRiskScore() {
        return riskScore;
    }

    public RiskLevel getRiskLevel() {
        return riskLevel;
    }

    public List<RiskFactor> getRiskFactors() {
        return riskFactors;
    }

    public String getRecommendations() {
        return recommendations;
    }

    public Instant getAssessedAt() {
        return assessedAt;
    }
}
