package com.PassageAI.backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "language_tests")
public class LanguageTest extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "profile_id", nullable = false)
    private ApplicantProfile profile;

    @Enumerated(EnumType.STRING)
    @Column(name = "test_type", nullable = false, length = 20)
    private LanguageTestType testType;

    @Column(name = "overall_score", nullable = false, precision = 5, scale = 2)
    private BigDecimal overallScore;

    @Column(name = "test_date", nullable = false)
    private LocalDate testDate;

    @Column(name = "expiry_date")
    private LocalDate expiryDate;

    protected LanguageTest() {
        // Required by JPA.
    }

    public LanguageTest(LanguageTestType testType, BigDecimal overallScore,
                        LocalDate testDate, LocalDate expiryDate) {
        update(testType, overallScore, testDate, expiryDate);
    }

    public void update(LanguageTestType testType, BigDecimal overallScore,
                       LocalDate testDate, LocalDate expiryDate) {
        this.testType = testType;
        this.overallScore = overallScore;
        this.testDate = testDate;
        this.expiryDate = expiryDate;
    }

    void attachTo(ApplicantProfile profile) {
        this.profile = profile;
    }

    public ApplicantProfile getProfile() {
        return profile;
    }

    public LanguageTestType getTestType() {
        return testType;
    }

    public BigDecimal getOverallScore() {
        return overallScore;
    }

    public LocalDate getTestDate() {
        return testDate;
    }

    public LocalDate getExpiryDate() {
        return expiryDate;
    }
}
