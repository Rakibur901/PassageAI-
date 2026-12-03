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
@Table(name = "educations")
public class Education extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "profile_id", nullable = false)
    private ApplicantProfile profile;

    @Column(nullable = false, length = 160)
    private String institution;

    @Enumerated(EnumType.STRING)
    @Column(name = "degree_level", nullable = false, length = 20)
    private DegreeLevel degreeLevel;

    @Column(name = "field_of_study", nullable = false, length = 120)
    private String fieldOfStudy;

    @Column(length = 80)
    private String country;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date")
    private LocalDate endDate;

    @Column(precision = 5, scale = 2)
    private BigDecimal gpa;

    @Column(name = "grading_scale", precision = 5, scale = 2)
    private BigDecimal gradingScale;

    protected Education() {
        // Required by JPA.
    }

    public Education(String institution, DegreeLevel degreeLevel, String fieldOfStudy,
                     String country, LocalDate startDate, LocalDate endDate,
                     BigDecimal gpa, BigDecimal gradingScale) {
        update(institution, degreeLevel, fieldOfStudy, country, startDate, endDate, gpa, gradingScale);
    }

    public void update(String institution, DegreeLevel degreeLevel, String fieldOfStudy,
                       String country, LocalDate startDate, LocalDate endDate,
                       BigDecimal gpa, BigDecimal gradingScale) {
        this.institution = institution;
        this.degreeLevel = degreeLevel;
        this.fieldOfStudy = fieldOfStudy;
        this.country = country;
        this.startDate = startDate;
        this.endDate = endDate;
        this.gpa = gpa;
        this.gradingScale = gradingScale;
    }

    void attachTo(ApplicantProfile profile) {
        this.profile = profile;
    }

    public ApplicantProfile getProfile() {
        return profile;
    }

    public String getInstitution() {
        return institution;
    }

    public DegreeLevel getDegreeLevel() {
        return degreeLevel;
    }

    public String getFieldOfStudy() {
        return fieldOfStudy;
    }

    public String getCountry() {
        return country;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public BigDecimal getGpa() {
        return gpa;
    }

    public BigDecimal getGradingScale() {
        return gradingScale;
    }
}
