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
@Table(name = "scholarships")
public class Scholarship extends BaseEntity {

    @Column(nullable = false, length = 180)
    private String name;

    @Column(nullable = false, length = 180)
    private String provider;

    @Column(nullable = false, length = 80)
    private String country;

    /**
     * Optional: a scholarship can belong to one university or be open nationally.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "university_id")
    private University university;

    @Enumerated(EnumType.STRING)
    @Column(name = "funding_type", nullable = false, length = 20)
    private FundingType fundingType;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, length = 3)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(name = "degree_level", nullable = false, length = 20)
    private DegreeLevel degreeLevel;

    @Column(columnDefinition = "TEXT")
    private String eligibility;

    @Column(nullable = false)
    private LocalDate deadline;

    @Column(length = 255)
    private String link;

    protected Scholarship() {
        // Required by JPA.
    }

    public Scholarship(String name, String provider, String country, University university,
                       FundingType fundingType, BigDecimal amount, String currency,
                       DegreeLevel degreeLevel, String eligibility, LocalDate deadline,
                       String link) {
        attachTo(university);
        updateDetails(name, provider, country, fundingType, amount, currency, degreeLevel,
                eligibility, deadline, link);
    }

    public void updateDetails(String name, String provider, String country,
                              FundingType fundingType, BigDecimal amount, String currency,
                              DegreeLevel degreeLevel, String eligibility, LocalDate deadline,
                              String link) {
        this.name = name;
        this.provider = provider;
        this.country = country;
        this.fundingType = fundingType;
        this.amount = amount;
        this.currency = currency;
        this.degreeLevel = degreeLevel;
        this.eligibility = eligibility;
        this.deadline = deadline;
        this.link = link;
    }

    /**
     * Used by admin updates. Pass {@code null} for a scholarship that is open
     * nationally rather than tied to one university.
     */
    public void assignUniversity(University university) {
        this.university = university;
    }

    void attachTo(University university) {
        this.university = university;
    }

    public String getName() {
        return name;
    }

    public String getProvider() {
        return provider;
    }

    public String getCountry() {
        return country;
    }

    public University getUniversity() {
        return university;
    }

    public FundingType getFundingType() {
        return fundingType;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getCurrency() {
        return currency;
    }

    public DegreeLevel getDegreeLevel() {
        return degreeLevel;
    }

    public String getEligibility() {
        return eligibility;
    }

    public LocalDate getDeadline() {
        return deadline;
    }

    public String getLink() {
        return link;
    }
}
