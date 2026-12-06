package com.PassageAI.backend.entity;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import org.hibernate.annotations.BatchSize;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "occupations")
public class Occupation extends BaseEntity {

    @Column(nullable = false, length = 160)
    private String title;

    @Column(length = 40)
    private String code;

    @Column(columnDefinition = "TEXT")
    private String description;

    @ElementCollection
    @CollectionTable(name = "occupation_skills",
            joinColumns = @JoinColumn(name = "occupation_id"))
    @Column(name = "skill", nullable = false, length = 80)
    @BatchSize(size = 50)
    private List<String> requiredSkills = new ArrayList<>();

    @Enumerated(EnumType.STRING)
    @Column(name = "min_qualification", nullable = false, length = 20)
    private DegreeLevel minQualification;

    @Enumerated(EnumType.STRING)
    @Column(name = "demand_level", nullable = false, length = 20)
    private DemandLevel demandLevel;

    @Column(name = "average_salary", precision = 12, scale = 2)
    private BigDecimal averageSalary;

    @Column(length = 3)
    private String currency;

    @Column(nullable = false, length = 80)
    private String country;

    protected Occupation() {
        // Required by JPA.
    }

    public Occupation(String title, String code, String description, List<String> requiredSkills,
                      DegreeLevel minQualification, DemandLevel demandLevel,
                      BigDecimal averageSalary, String currency, String country) {
        updateDetails(title, code, description, requiredSkills, minQualification, demandLevel,
                averageSalary, currency, country);
    }

    public void updateDetails(String title, String code, String description,
                              List<String> requiredSkills, DegreeLevel minQualification,
                              DemandLevel demandLevel, BigDecimal averageSalary,
                              String currency, String country) {
        this.title = title;
        this.code = code;
        this.description = description;
        this.requiredSkills.clear();
        if (requiredSkills != null) {
            this.requiredSkills.addAll(requiredSkills);
        }
        this.minQualification = minQualification;
        this.demandLevel = demandLevel;
        this.averageSalary = averageSalary;
        this.currency = currency;
        this.country = country;
    }

    public String getTitle() {
        return title;
    }

    public String getCode() {
        return code;
    }

    public String getDescription() {
        return description;
    }

    public List<String> getRequiredSkills() {
        return requiredSkills;
    }

    public DegreeLevel getMinQualification() {
        return minQualification;
    }

    public DemandLevel getDemandLevel() {
        return demandLevel;
    }

    public BigDecimal getAverageSalary() {
        return averageSalary;
    }

    public String getCurrency() {
        return currency;
    }

    public String getCountry() {
        return country;
    }
}
