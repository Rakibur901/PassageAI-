package com.PassageAI.backend.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.PassageAI.backend.entity.ApplicantProfile;
import com.PassageAI.backend.entity.DegreeLevel;
import com.PassageAI.backend.entity.Education;
import com.PassageAI.backend.entity.LanguageTest;
import com.PassageAI.backend.entity.LanguageTestType;
import com.PassageAI.backend.entity.Program;
import com.PassageAI.backend.entity.Role;
import com.PassageAI.backend.entity.University;
import com.PassageAI.backend.entity.User;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class EligibilityEvaluatorTest {

    private static final University UNIVERSITY = new University("Test University",
            "United Kingdom", "London", null, 10, null, true);

    @Test
    void programmeWithoutRequirementsIsEligibleEvenWithoutAProfile() {
        EligibilityEvaluator.Result result =
                EligibilityEvaluator.evaluate(program(null, null), Optional.empty());

        assertThat(result.eligible()).isTrue();
        assertThat(result.gaps()).isEmpty();
    }

    @Test
    void missingProfileLeavesKnownRequirementsUndecided() {
        EligibilityEvaluator.Result result =
                EligibilityEvaluator.evaluate(program(new BigDecimal("3.20"),
                        new BigDecimal("6.5")), Optional.empty());

        assertThat(result.eligible()).isNull();
        assertThat(result.gaps()).anyMatch(gap -> gap.contains("profile"));
    }

    @Test
    void missingGpaIsUnknownNotIneligible() {
        ApplicantProfile profile = profile();

        EligibilityEvaluator.Result result = EligibilityEvaluator.evaluate(
                program(new BigDecimal("3.20"), null), Optional.of(profile));

        assertThat(result.eligible()).isNull();
        assertThat(result.gaps()).anyMatch(gap -> gap.contains("Add your GPA"));
    }

    @Test
    void gpaBelowTheMinimumIsIneligible() {
        ApplicantProfile profile = profile();
        profile.addEducation(education("2.50", "4.0"));

        EligibilityEvaluator.Result result = EligibilityEvaluator.evaluate(
                program(new BigDecimal("3.20"), null), Optional.of(profile));

        assertThat(result.eligible()).isFalse();
        assertThat(result.gaps()).anyMatch(gap -> gap.contains("below the 3.2 minimum"));
    }

    @Test
    void gpaOnAnotherScaleIsNormalisedToFour() {
        ApplicantProfile profile = profile();
        profile.addEducation(education("4.60", "5.0"));

        EligibilityEvaluator.Result result = EligibilityEvaluator.evaluate(
                program(new BigDecimal("3.20"), null), Optional.of(profile));

        assertThat(result.eligible()).isTrue();
    }

    @Test
    void toeflIsConvertedToAnIeltsBandBeforeComparing() {
        ApplicantProfile profile = profile();
        profile.addLanguageTest(languageTest(LanguageTestType.TOEFL, "100",
                LocalDate.now().plusYears(1)));

        EligibilityEvaluator.Result result = EligibilityEvaluator.evaluate(
                program(null, new BigDecimal("6.5")), Optional.of(profile));

        assertThat(result.eligible()).isTrue();
    }

    @Test
    void aLowerToeflScoreDoesNotMeetTheMinimum() {
        ApplicantProfile profile = profile();
        profile.addLanguageTest(languageTest(LanguageTestType.TOEFL, "60",
                LocalDate.now().plusYears(1)));

        EligibilityEvaluator.Result result = EligibilityEvaluator.evaluate(
                program(null, new BigDecimal("6.5")), Optional.of(profile));

        assertThat(result.eligible()).isFalse();
        assertThat(result.gaps()).anyMatch(gap -> gap.contains("English"));
    }

    @Test
    void expiredTestsAreIgnored() {
        ApplicantProfile profile = profile();
        profile.addLanguageTest(languageTest(LanguageTestType.IELTS, "7.5",
                LocalDate.now().minusDays(1)));

        EligibilityEvaluator.Result result = EligibilityEvaluator.evaluate(
                program(null, new BigDecimal("6.5")), Optional.of(profile));

        assertThat(result.eligible()).isNull();
        assertThat(result.gaps()).anyMatch(gap -> gap.contains("English"));
    }

    @Test
    void unconvertibleTestTypesAreIgnored() {
        ApplicantProfile profile = profile();
        profile.addLanguageTest(languageTest(LanguageTestType.OTHER, "9.0",
                LocalDate.now().plusYears(1)));

        EligibilityEvaluator.Result result = EligibilityEvaluator.evaluate(
                program(null, new BigDecimal("6.5")), Optional.of(profile));

        assertThat(result.eligible()).isNull();
    }

    @Test
    void theBestTestIsUsed() {
        ApplicantProfile profile = profile();
        profile.addLanguageTest(languageTest(LanguageTestType.IELTS, "6.0",
                LocalDate.now().plusYears(1)));
        profile.addLanguageTest(languageTest(LanguageTestType.IELTS, "7.0",
                LocalDate.now().plusYears(1)));

        EligibilityEvaluator.Result result = EligibilityEvaluator.evaluate(
                program(null, new BigDecimal("6.5")), Optional.of(profile));

        assertThat(result.eligible()).isTrue();
    }

    private static Program program(BigDecimal minGpa, BigDecimal minLanguageScore) {
        Program program = new Program(UNIVERSITY, "MSc Computing", DegreeLevel.MASTER,
                "Computer Science", 12, new BigDecimal("30000"), "GBP", minGpa,
                minLanguageScore, "September 2027", LocalDate.of(2027, 5, 31));
        ReflectionTestUtils.setField(program, "id", UUID.randomUUID());
        return program;
    }

    private static ApplicantProfile profile() {
        return new ApplicantProfile(
                new User("applicant@example.com", "hash", Role.APPLICANT), "Test Applicant");
    }

    private static Education education(String gpa, String scale) {
        return new Education("Test University", DegreeLevel.BACHELOR, "Computer Science",
                "Bangladesh", LocalDate.of(2021, 1, 1), LocalDate.of(2025, 1, 1),
                new BigDecimal(gpa), new BigDecimal(scale));
    }

    private static LanguageTest languageTest(LanguageTestType type, String score,
                                             LocalDate expiryDate) {
        return new LanguageTest(type, new BigDecimal(score), LocalDate.now().minusMonths(6),
                expiryDate);
    }
}
