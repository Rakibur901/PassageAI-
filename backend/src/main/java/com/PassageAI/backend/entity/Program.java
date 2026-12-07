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
@Table(name = "programs")
public class Program extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "university_id", nullable = false)
    private University university;

    @Column(nullable = false, length = 180)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "degree_level", nullable = false, length = 20)
    private DegreeLevel degreeLevel;

    @Column(nullable = false, length = 120)
    private String field;

    @Column(name = "duration_months", nullable = false)
    private int durationMonths;

    @Column(name = "tuition_per_year", nullable = false, precision = 12, scale = 2)
    private BigDecimal tuitionPerYear;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(name = "min_gpa", precision = 3, scale = 2)
    private BigDecimal minGpa;

    @Column(name = "min_language_score", precision = 4, scale = 1)
    private BigDecimal minLanguageScore;

    @Column(length = 40)
    private String intake;

    @Column(name = "application_deadline")
    private LocalDate applicationDeadline;

    protected Program() {
        // Required by JPA.
    }

    public Program(University university, String name, DegreeLevel degreeLevel, String field,
                   int durationMonths, BigDecimal tuitionPerYear, String currency,
                   BigDecimal minGpa, BigDecimal minLanguageScore, String intake,
                   LocalDate applicationDeadline) {
        attachTo(university);
        updateDetails(name, degreeLevel, field, durationMonths, tuitionPerYear, currency,
                minGpa, minLanguageScore, intake, applicationDeadline);
    }

    public void updateDetails(String name, DegreeLevel degreeLevel, String field,
                              int durationMonths, BigDecimal tuitionPerYear, String currency,
                              BigDecimal minGpa, BigDecimal minLanguageScore, String intake,
                              LocalDate applicationDeadline) {
        this.name = name;
        this.degreeLevel = degreeLevel;
        this.field = field;
        this.durationMonths = durationMonths;
        this.tuitionPerYear = tuitionPerYear;
        this.currency = currency;
        this.minGpa = minGpa;
        this.minLanguageScore = minLanguageScore;
        this.intake = intake;
        this.applicationDeadline = applicationDeadline;
    }

    /**
     * Used by admin updates; creation goes through the constructor or
     * {@link University#addProgram(Program)}.
     */
    public void moveTo(University university) {
        this.university = university;
    }

    void attachTo(University university) {
        this.university = university;
    }

    public University getUniversity() {
        return university;
    }

    public String getName() {
        return name;
    }

    public DegreeLevel getDegreeLevel() {
        return degreeLevel;
    }

    public String getField() {
        return field;
    }

    public int getDurationMonths() {
        return durationMonths;
    }

    public BigDecimal getTuitionPerYear() {
        return tuitionPerYear;
    }

    public String getCurrency() {
        return currency;
    }

    public BigDecimal getMinGpa() {
        return minGpa;
    }

    public BigDecimal getMinLanguageScore() {
        return minLanguageScore;
    }

    public String getIntake() {
        return intake;
    }

    public LocalDate getApplicationDeadline() {
        return applicationDeadline;
    }
}
