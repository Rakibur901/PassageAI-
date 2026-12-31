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
@Table(name = "standardized_tests")
public class StandardizedTest extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "profile_id", nullable = false)
    private ApplicantProfile profile;

    @Enumerated(EnumType.STRING)
    @Column(name = "test_type", nullable = false, length = 16)
    private StandardizedTestType testType;

    @Column(name = "total_score", nullable = false, precision = 6, scale = 2)
    private BigDecimal totalScore;

    /**
     * Optional section score: Reading & Writing (SAT 200-800) or Verbal (GRE 130-170).
     */
    @Column(name = "verbal_score", precision = 5, scale = 2)
    private BigDecimal verbalScore;

    /**
     * Optional section score: Math (SAT 200-800) or Quantitative (GRE 130-170).
     */
    @Column(name = "quant_score", precision = 5, scale = 2)
    private BigDecimal quantScore;

    /**
     * Optional Analytical Writing score (GRE 0.0-6.0 in 0.5 increments).
     */
    @Column(name = "writing_score", precision = 3, scale = 1)
    private BigDecimal writingScore;

    @Column(name = "test_date", nullable = false)
    private LocalDate testDate;

    @Column(name = "expiry_date")
    private LocalDate expiryDate;

    protected StandardizedTest() {
        // Required by JPA.
    }

    public StandardizedTest(StandardizedTestType testType, BigDecimal totalScore,
                            BigDecimal verbalScore, BigDecimal quantScore,
                            BigDecimal writingScore, LocalDate testDate,
                            LocalDate expiryDate) {
        update(testType, totalScore, verbalScore, quantScore, writingScore, testDate, expiryDate);
    }

    public void update(StandardizedTestType testType, BigDecimal totalScore,
                       BigDecimal verbalScore, BigDecimal quantScore,
                       BigDecimal writingScore, LocalDate testDate,
                       LocalDate expiryDate) {
        this.testType = testType;
        this.totalScore = totalScore;
        this.verbalScore = verbalScore;
        this.quantScore = quantScore;
        this.writingScore = writingScore;
        this.testDate = testDate;
        this.expiryDate = expiryDate;
    }

    void attachTo(ApplicantProfile profile) {
        this.profile = profile;
    }

    public ApplicantProfile getProfile() {
        return profile;
    }

    public StandardizedTestType getTestType() {
        return testType;
    }

    public BigDecimal getTotalScore() {
        return totalScore;
    }

    public BigDecimal getVerbalScore() {
        return verbalScore;
    }

    public BigDecimal getQuantScore() {
        return quantScore;
    }

    public BigDecimal getWritingScore() {
        return writingScore;
    }

    public LocalDate getTestDate() {
        return testDate;
    }

    public LocalDate getExpiryDate() {
        return expiryDate;
    }
}
