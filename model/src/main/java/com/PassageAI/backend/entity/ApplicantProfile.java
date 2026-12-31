package com.PassageAI.backend.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Applicant-owned profile data. Login identity stays in {@link User}; this entity
 * is created lazily on the applicant's first save.
 */
@Entity
@Table(name = "applicant_profiles")
public class ApplicantProfile extends BaseEntity {

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Column(name = "full_name", nullable = false, length = 120)
    private String fullName;

    @Column(name = "date_of_birth")
    private LocalDate dateOfBirth;

    @Column(length = 80)
    private String nationality;

    @Column(name = "country_of_residence", length = 80)
    private String countryOfResidence;

    @Column(length = 30)
    private String phone;

    @Column(name = "target_country", length = 80)
    private String targetCountry;

    @Enumerated(EnumType.STRING)
    @Column(name = "target_degree_level", length = 20)
    private DegreeLevel targetDegreeLevel;

    @Column(name = "target_field", length = 120)
    private String targetField;

    @Column(name = "intended_intake", length = 40)
    private String intendedIntake;

    @Column(name = "yearly_budget", precision = 12, scale = 2)
    private BigDecimal yearlyBudget;

    @Column(name = "budget_currency", length = 3)
    private String budgetCurrency;

    @OneToMany(mappedBy = "profile", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("startDate DESC")
    private List<Education> educations = new ArrayList<>();

    @OneToMany(mappedBy = "profile", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("startDate DESC")
    private List<WorkExperience> workExperiences = new ArrayList<>();

    @OneToMany(mappedBy = "profile", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("testDate DESC")
    private List<LanguageTest> languageTests = new ArrayList<>();

    @OneToMany(mappedBy = "profile", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("testDate DESC")
    private List<StandardizedTest> standardizedTests = new ArrayList<>();

    protected ApplicantProfile() {
        // Required by JPA.
    }

    public ApplicantProfile(User user, String fullName) {
        this.user = user;
        this.fullName = fullName;
    }

    public void updateDetails(String fullName, LocalDate dateOfBirth, String nationality,
                              String countryOfResidence, String phone, String targetCountry,
                              DegreeLevel targetDegreeLevel, String targetField,
                              String intendedIntake, BigDecimal yearlyBudget,
                              String budgetCurrency) {
        this.fullName = fullName;
        this.dateOfBirth = dateOfBirth;
        this.nationality = nationality;
        this.countryOfResidence = countryOfResidence;
        this.phone = phone;
        this.targetCountry = targetCountry;
        this.targetDegreeLevel = targetDegreeLevel;
        this.targetField = targetField;
        this.intendedIntake = intendedIntake;
        this.yearlyBudget = yearlyBudget;
        this.budgetCurrency = budgetCurrency;
    }

    /**
     * Ten personal fields are worth 6 points each (60), then one block per section:
     * 20 for at least one education, 10 for a language test, 10 for work experience.
     *
     * <p>Call this inside a transaction: the child collections are lazy.</p>
     */
    public int getCompletionPercent() {
        int percent = 0;
        if (hasText(fullName)) {
            percent += 6;
        }
        if (dateOfBirth != null) {
            percent += 6;
        }
        if (hasText(nationality)) {
            percent += 6;
        }
        if (hasText(countryOfResidence)) {
            percent += 6;
        }
        if (hasText(phone)) {
            percent += 6;
        }
        if (hasText(targetCountry)) {
            percent += 6;
        }
        if (targetDegreeLevel != null) {
            percent += 6;
        }
        if (hasText(targetField)) {
            percent += 6;
        }
        if (hasText(intendedIntake)) {
            percent += 6;
        }
        if (yearlyBudget != null) {
            percent += 6;
        }
        if (!educations.isEmpty()) {
            percent += 20;
        }
        if (!languageTests.isEmpty()) {
            percent += 10;
        }
        if (!workExperiences.isEmpty()) {
            percent += 10;
        }
        return percent;
    }

    public boolean isComplete() {
        return getCompletionPercent() == 100;
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    public void addEducation(Education education) {
        education.attachTo(this);
        educations.add(education);
    }

    public void removeEducation(Education education) {
        educations.remove(education);
    }

    public void addWorkExperience(WorkExperience workExperience) {
        workExperience.attachTo(this);
        workExperiences.add(workExperience);
    }

    public void removeWorkExperience(WorkExperience workExperience) {
        workExperiences.remove(workExperience);
    }

    public void addLanguageTest(LanguageTest languageTest) {
        languageTest.attachTo(this);
        languageTests.add(languageTest);
    }

    public void removeLanguageTest(LanguageTest languageTest) {
        languageTests.remove(languageTest);
    }

    public void addStandardizedTest(StandardizedTest standardizedTest) {
        standardizedTest.attachTo(this);
        standardizedTests.add(standardizedTest);
    }

    public void removeStandardizedTest(StandardizedTest standardizedTest) {
        standardizedTests.remove(standardizedTest);
    }

    public User getUser() {
        return user;
    }

    public String getFullName() {
        return fullName;
    }

    public LocalDate getDateOfBirth() {
        return dateOfBirth;
    }

    public String getNationality() {
        return nationality;
    }

    public String getCountryOfResidence() {
        return countryOfResidence;
    }

    public String getPhone() {
        return phone;
    }

    public String getTargetCountry() {
        return targetCountry;
    }

    public DegreeLevel getTargetDegreeLevel() {
        return targetDegreeLevel;
    }

    public String getTargetField() {
        return targetField;
    }

    public String getIntendedIntake() {
        return intendedIntake;
    }

    public BigDecimal getYearlyBudget() {
        return yearlyBudget;
    }

    public String getBudgetCurrency() {
        return budgetCurrency;
    }

    public List<Education> getEducations() {
        return educations;
    }

    public List<WorkExperience> getWorkExperiences() {
        return workExperiences;
    }

    public List<LanguageTest> getLanguageTests() {
        return languageTests;
    }

    public List<StandardizedTest> getStandardizedTests() {
        return standardizedTests;
    }
}
