package com.passageai.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "applicant_profiles")
public class ApplicantProfile extends RecordTimestamps {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Column(name = "full_name", length = 200)
    private String fullName;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "nationality_country_id")
    private Country nationalityCountry;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "current_country_id")
    private Country currentCountry;

    @Column(name = "birth_date")
    private LocalDate birthDate;

    @Column(name = "education_level", length = 100)
    private String educationLevel;

    @Column(name = "field_of_study", length = 200)
    private String fieldOfStudy;

    @Column(precision = 4, scale = 2)
    private BigDecimal gpa;

    @Column(name = "experience_years", precision = 4, scale = 1)
    private BigDecimal experienceYears;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private List<String> skills;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "preferred_destination_country_id")
    private Country preferredDestinationCountry;

    @Column(name = "preferred_level", length = 100)
    private String preferredLevel;

    @Column(nullable = false, length = 100)
    private String timezone = "UTC";

    protected ApplicantProfile() {}
}
