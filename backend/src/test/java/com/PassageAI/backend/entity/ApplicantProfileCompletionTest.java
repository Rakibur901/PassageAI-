package com.PassageAI.backend.entity;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class ApplicantProfileCompletionTest {

    @Test
    void onlyFullNameCountsSixPoints() {
        ApplicantProfile profile = profile("Ayesha Rahman");

        assertThat(profile.getCompletionPercent()).isEqualTo(6);
        assertThat(profile.isComplete()).isFalse();
    }

    @Test
    void blankFullNameDoesNotCount() {
        ApplicantProfile profile = profile("   ");

        assertThat(profile.getCompletionPercent()).isZero();
    }

    @Test
    void allPersonalFieldsCountSixtyPoints() {
        ApplicantProfile profile = fullPersonalProfile();

        assertThat(profile.getCompletionPercent()).isEqualTo(60);
        assertThat(profile.isComplete()).isFalse();
    }

    @Test
    void eachSectionAddsItsBlock() {
        ApplicantProfile profile = fullPersonalProfile();

        profile.addEducation(education());
        assertThat(profile.getCompletionPercent()).isEqualTo(80);

        profile.addLanguageTest(languageTest());
        assertThat(profile.getCompletionPercent()).isEqualTo(90);

        profile.addWorkExperience(workExperience());
        assertThat(profile.getCompletionPercent()).isEqualTo(100);
        assertThat(profile.isComplete()).isTrue();
    }

    @Test
    void removingEducationDropsTheEducationBlock() {
        ApplicantProfile profile = fullPersonalProfile();
        Education education = education();
        profile.addEducation(education);

        profile.removeEducation(education);

        assertThat(profile.getCompletionPercent()).isEqualTo(60);
        assertThat(profile.getEducations()).isEmpty();
    }

    private static ApplicantProfile profile(String fullName) {
        User user = new User("applicant@example.com", "hash", Role.APPLICANT);
        return new ApplicantProfile(user, fullName);
    }

    private static ApplicantProfile fullPersonalProfile() {
        ApplicantProfile profile = profile("Ayesha Rahman");
        profile.updateDetails(
                "Ayesha Rahman",
                LocalDate.of(2001, 4, 12),
                "Bangladeshi",
                "Bangladesh",
                "+8801700000000",
                "Germany",
                DegreeLevel.MASTER,
                "Computer Science",
                "Fall 2027",
                new BigDecimal("18000.00"),
                "EUR");
        return profile;
    }

    private static Education education() {
        return new Education(
                "BRAC University",
                DegreeLevel.BACHELOR,
                "Computer Science",
                "Bangladesh",
                LocalDate.of(2019, 1, 1),
                LocalDate.of(2023, 12, 31),
                new BigDecimal("3.75"),
                new BigDecimal("4.00"));
    }

    private static WorkExperience workExperience() {
        return new WorkExperience(
                "Acme Ltd",
                "Software Engineer",
                LocalDate.of(2024, 1, 1),
                null,
                true,
                "Backend work");
    }

    private static LanguageTest languageTest() {
        return new LanguageTest(
                LanguageTestType.IELTS,
                new BigDecimal("7.50"),
                LocalDate.of(2025, 1, 15),
                LocalDate.of(2027, 1, 15));
    }
}
