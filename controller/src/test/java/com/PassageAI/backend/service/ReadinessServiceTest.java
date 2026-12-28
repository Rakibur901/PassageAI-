package com.PassageAI.backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.PassageAI.backend.dto.ProofOfFundsAssessmentResponse;
import com.PassageAI.backend.dto.ReadinessReport;
import com.PassageAI.backend.entity.ApplicantProfile;
import com.PassageAI.backend.entity.Application;
import com.PassageAI.backend.entity.DegreeLevel;
import com.PassageAI.backend.entity.Document;
import com.PassageAI.backend.entity.DocumentType;
import com.PassageAI.backend.entity.Education;
import com.PassageAI.backend.entity.LanguageTest;
import com.PassageAI.backend.entity.LanguageTestType;
import com.PassageAI.backend.entity.Program;
import com.PassageAI.backend.entity.Role;
import com.PassageAI.backend.entity.University;
import com.PassageAI.backend.entity.User;
import com.PassageAI.backend.entity.ValidationStatus;
import com.PassageAI.backend.entity.VisaRequirement;
import com.PassageAI.backend.entity.WorkExperience;
import com.PassageAI.backend.exception.ResourceNotFoundException;
import com.PassageAI.backend.repository.ApplicantProfileRepository;
import com.PassageAI.backend.repository.ApplicationRepository;
import com.PassageAI.backend.repository.DocumentRepository;
import com.PassageAI.backend.repository.VisaRequirementRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class ReadinessServiceTest {

    private static final Clock CLOCK =
            Clock.fixed(Instant.parse("2026-12-21T08:00:00Z"), ZoneOffset.UTC);
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 21);
    private static final String COUNTRY = "United Kingdom";

    @Mock
    private ApplicantProfileRepository profileRepository;

    @Mock
    private DocumentRepository documentRepository;

    @Mock
    private VisaRequirementRepository visaRequirementRepository;

    @Mock
    private ApplicationRepository applicationRepository;

    @Mock
    private FinancialService financialService;

    private ReadinessService service() {
        return new ReadinessService(profileRepository, documentRepository,
                visaRequirementRepository, applicationRepository, financialService, CLOCK);
    }

    @Test
    void noProfileIsNotFound() {
        UUID userId = UUID.randomUUID();
        when(profileRepository.findByUserId(userId)).thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class,
                () -> service().calculateReadiness(userId));

        assertThat(exception.getMessage()).isEqualTo("Profile not found");
        verifyNoInteractions(documentRepository, visaRequirementRepository,
                applicationRepository, financialService);
    }

    @Test
    void aFreshProfileScoresOnlyTheProfileBlockAndListsEveryMissingItem() {
        Fixture fixture = fixture();
        stubProfile(fixture);
        when(documentRepository.findByOwnerIdOrderByCreatedAtDesc(fixture.user().getId()))
                .thenReturn(List.of());
        when(applicationRepository.findByProfileId(eq(fixture.profile().getId()),
                any(Pageable.class))).thenReturn(new PageImpl<>(List.of()));

        ReadinessReport report = service().calculateReadiness(fixture.user().getId());

        // Only fullName is filled: 6% of 40 points rounds to 2.
        assertThat(report.score()).isEqualTo(2);
        assertThat(report.breakdown())
                .containsExactly(
                        org.assertj.core.data.MapEntry.entry("profile", 2),
                        org.assertj.core.data.MapEntry.entry("documents", 0),
                        org.assertj.core.data.MapEntry.entry("language", 0),
                        org.assertj.core.data.MapEntry.entry("funds", 0));
        assertThat(report.missingItems())
                .anyMatch(item -> item.contains("date of birth")
                        && item.contains("nationality")
                        && item.contains("yearly budget"))
                .contains("Add at least one education entry.")
                .contains("Add at least one work experience entry.")
                .contains("Upload 4 more required documents: CV, LANGUAGE_CERTIFICATE, PASSPORT, TRANSCRIPT.")
                .contains("Add a valid English test score.")
                .contains("Create an application to plan and check your funds.");
        verifyNoInteractions(visaRequirementRepository, financialService);
    }

    @Test
    void aCompleteProfileWithValidDocumentsLanguageAndFundsScores100() {
        Fixture fixture = completeFixture();
        stubProfile(fixture);
        stubRequirement(requirement(Set.of(DocumentType.PASSPORT, DocumentType.TRANSCRIPT)));
        Document passport = document(fixture.user(), DocumentType.PASSPORT,
                LocalDate.of(2031, 4, 12));
        passport.markValidation(ValidationStatus.VALID, "ok");
        Document transcript = document(fixture.user(), DocumentType.TRANSCRIPT, null);
        transcript.markValidation(ValidationStatus.VALID, "ok");
        when(documentRepository.findByOwnerIdOrderByCreatedAtDesc(fixture.user().getId()))
                .thenReturn(List.of(passport, transcript));
        Application application = stubLatestApplication(fixture);
        stubAssessment(fixture, application, true, true);

        ReadinessReport report = service().calculateReadiness(fixture.user().getId());

        assertThat(report.score()).isEqualTo(100);
        assertThat(report.breakdown()).containsExactly(
                org.assertj.core.data.MapEntry.entry("profile", 40),
                org.assertj.core.data.MapEntry.entry("documents", 25),
                org.assertj.core.data.MapEntry.entry("language", 15),
                org.assertj.core.data.MapEntry.entry("funds", 20));
        assertThat(report.missingItems()).isEmpty();
        assertThat(report.breakdown().values().stream().mapToInt(Integer::intValue).sum())
                .isEqualTo(report.score());
    }

    @Test
    void expiredAndInvalidDocumentsLowerTheDocumentsBlock() {
        Fixture fixture = completeFixture();
        stubProfile(fixture);
        stubRequirement(requirement(Set.of(
                DocumentType.PASSPORT, DocumentType.TRANSCRIPT,
                DocumentType.BANK_STATEMENT, DocumentType.LANGUAGE_CERTIFICATE)));
        Document passport = document(fixture.user(), DocumentType.PASSPORT,
                LocalDate.of(2031, 4, 12));
        passport.markValidation(ValidationStatus.VALID, "ok");
        Document expiredTranscript = document(fixture.user(), DocumentType.TRANSCRIPT,
                TODAY.minusDays(1));
        expiredTranscript.markValidation(ValidationStatus.VALID, "ok");
        Document invalidBankStatement = document(fixture.user(),
                DocumentType.BANK_STATEMENT, LocalDate.of(2030, 1, 1));
        invalidBankStatement.markValidation(ValidationStatus.INVALID, "bad scan");
        when(documentRepository.findByOwnerIdOrderByCreatedAtDesc(fixture.user().getId()))
                .thenReturn(List.of(passport, expiredTranscript, invalidBankStatement));
        Application application = stubLatestApplication(fixture);
        stubAssessment(fixture, application, true, true);

        ReadinessReport report = service().calculateReadiness(fixture.user().getId());

        // 1 of 4 ready = round(6.25) = 6 points.
        assertThat(report.breakdown().get("documents")).isEqualTo(6);
        assertThat(report.score()).isEqualTo(81);
        assertThat(report.missingItems())
                .contains("Upload 3 more required documents: BANK_STATEMENT, LANGUAGE_CERTIFICATE, TRANSCRIPT.");
    }

    @Test
    void aValidCopyStillCountsWhenAnotherCopyOfTheSameTypeIsExpired() {
        Fixture fixture = completeFixture();
        stubProfile(fixture);
        stubRequirement(requirement(Set.of(DocumentType.PASSPORT, DocumentType.TRANSCRIPT)));
        Document oldPassport = document(fixture.user(), DocumentType.PASSPORT,
                TODAY.minusDays(1));
        oldPassport.markValidation(ValidationStatus.VALID, "ok");
        Document currentPassport = document(fixture.user(), DocumentType.PASSPORT,
                LocalDate.of(2031, 4, 12));
        currentPassport.markValidation(ValidationStatus.VALID, "ok");
        Document transcript = document(fixture.user(), DocumentType.TRANSCRIPT, null);
        transcript.markValidation(ValidationStatus.VALID, "ok");
        when(documentRepository.findByOwnerIdOrderByCreatedAtDesc(fixture.user().getId()))
                .thenReturn(List.of(oldPassport, currentPassport, transcript));
        Application application = stubLatestApplication(fixture);
        stubAssessment(fixture, application, true, true);

        ReadinessReport report = service().calculateReadiness(fixture.user().getId());

        assertThat(report.breakdown().get("documents")).isEqualTo(25);
        assertThat(report.score()).isEqualTo(100);
    }

    @Test
    void unknownTargetCountryFallsBackToTheCoreDocumentSet() {
        Fixture fixture = completeFixture();
        fixture.profile().updateDetails("Test Applicant", LocalDate.of(2000, 1, 1),
                "Bangladesh", "Bangladesh", "+8801700000000", "Atlantis",
                DegreeLevel.MASTER, "Computer Science", "Fall 2027",
                new BigDecimal("30000.00"), "GBP");
        stubProfile(fixture);
        when(visaRequirementRepository.findFirstByCountryIgnoreCase("Atlantis"))
                .thenReturn(Optional.empty());
        when(documentRepository.findByOwnerIdOrderByCreatedAtDesc(fixture.user().getId()))
                .thenReturn(List.of());
        Application application = stubLatestApplication(fixture);
        stubAssessment(fixture, application, true, true);

        ReadinessReport report = service().calculateReadiness(fixture.user().getId());

        assertThat(report.breakdown().get("documents")).isZero();
        assertThat(report.score()).isEqualTo(75);
        assertThat(report.missingItems())
                .contains("Upload 4 more required documents: CV, LANGUAGE_CERTIFICATE, PASSPORT, TRANSCRIPT.");
    }

    @Test
    void aLanguageTestWithoutAnExpiryDateCountsAsValid() {
        Fixture fixture = completeFixture();
        replaceLanguageTest(fixture.profile(),
                new LanguageTest(LanguageTestType.IELTS, new BigDecimal("7.5"),
                        LocalDate.of(2020, 1, 1), null));
        stubProfile(fixture);
        stubRequirement(requirement(Set.of(DocumentType.PASSPORT)));
        Document passport = document(fixture.user(), DocumentType.PASSPORT,
                LocalDate.of(2031, 4, 12));
        passport.markValidation(ValidationStatus.VALID, "ok");
        when(documentRepository.findByOwnerIdOrderByCreatedAtDesc(fixture.user().getId()))
                .thenReturn(List.of(passport));
        Application application = stubLatestApplication(fixture);
        stubAssessment(fixture, application, true, true);

        ReadinessReport report = service().calculateReadiness(fixture.user().getId());

        assertThat(report.breakdown().get("language")).isEqualTo(15);
        assertThat(report.score()).isEqualTo(100);
    }

    @Test
    void onlyAnExpiredLanguageTestLosesTheLanguageBlock() {
        Fixture fixture = completeFixture();
        replaceLanguageTest(fixture.profile(),
                new LanguageTest(LanguageTestType.IELTS, new BigDecimal("7.5"),
                        LocalDate.of(2024, 1, 1), TODAY.minusDays(1)));
        stubProfile(fixture);
        stubRequirement(requirement(Set.of(DocumentType.PASSPORT)));
        Document passport = document(fixture.user(), DocumentType.PASSPORT,
                LocalDate.of(2031, 4, 12));
        passport.markValidation(ValidationStatus.VALID, "ok");
        when(documentRepository.findByOwnerIdOrderByCreatedAtDesc(fixture.user().getId()))
                .thenReturn(List.of(passport));
        Application application = stubLatestApplication(fixture);
        stubAssessment(fixture, application, true, true);

        ReadinessReport report = service().calculateReadiness(fixture.user().getId());

        assertThat(report.breakdown().get("language")).isZero();
        assertThat(report.score()).isEqualTo(85);
        assertThat(report.missingItems())
                .contains("Your English test has expired. Add a current test score.");
    }

    @Test
    void noApplicationLeavesFundsAtZeroWithAnActionableItem() {
        Fixture fixture = completeFixture();
        stubProfile(fixture);
        stubRequirement(requirement(Set.of(DocumentType.PASSPORT)));
        Document passport = document(fixture.user(), DocumentType.PASSPORT,
                LocalDate.of(2031, 4, 12));
        passport.markValidation(ValidationStatus.VALID, "ok");
        when(documentRepository.findByOwnerIdOrderByCreatedAtDesc(fixture.user().getId()))
                .thenReturn(List.of(passport));
        when(applicationRepository.findByProfileId(eq(fixture.profile().getId()),
                any(Pageable.class))).thenReturn(new PageImpl<>(List.of()));

        ReadinessReport report = service().calculateReadiness(fixture.user().getId());

        assertThat(report.breakdown().get("funds")).isZero();
        assertThat(report.score()).isEqualTo(80);
        assertThat(report.missingItems())
                .contains("Create an application to plan and check your funds.");
        verifyNoInteractions(financialService);
    }

    @Test
    void anUnsavedFinancialPlanLeavesFundsAtZero() {
        Fixture fixture = completeFixture();
        stubProfile(fixture);
        stubRequirement(requirement(Set.of(DocumentType.PASSPORT)));
        Document passport = document(fixture.user(), DocumentType.PASSPORT,
                LocalDate.of(2031, 4, 12));
        passport.markValidation(ValidationStatus.VALID, "ok");
        when(documentRepository.findByOwnerIdOrderByCreatedAtDesc(fixture.user().getId()))
                .thenReturn(List.of(passport));
        Application application = stubLatestApplication(fixture);
        stubAssessment(fixture, application, false, false);

        ReadinessReport report = service().calculateReadiness(fixture.user().getId());

        assertThat(report.breakdown().get("funds")).isZero();
        assertThat(report.score()).isEqualTo(80);
        assertThat(report.missingItems())
                .contains("Save your financial plan for your latest application.");
    }

    @Test
    void aFailedProofOfFundsAssessmentLeavesFundsAtZero() {
        Fixture fixture = completeFixture();
        stubProfile(fixture);
        stubRequirement(requirement(Set.of(DocumentType.PASSPORT)));
        Document passport = document(fixture.user(), DocumentType.PASSPORT,
                LocalDate.of(2031, 4, 12));
        passport.markValidation(ValidationStatus.VALID, "ok");
        when(documentRepository.findByOwnerIdOrderByCreatedAtDesc(fixture.user().getId()))
                .thenReturn(List.of(passport));
        Application application = stubLatestApplication(fixture);
        stubAssessment(fixture, application, true, false);

        ReadinessReport report = service().calculateReadiness(fixture.user().getId());

        assertThat(report.breakdown().get("funds")).isZero();
        assertThat(report.score()).isEqualTo(80);
        assertThat(report.missingItems())
                .contains("Cover the funding gap on your latest proof of funds assessment.");
    }

    // ---- helpers ---------------------------------------------------------

    private record Fixture(User user, ApplicantProfile profile) {
    }

    private static Fixture fixture() {
        User user = new User("applicant@example.com", "hash", Role.APPLICANT);
        ReflectionTestUtils.setField(user, "id", UUID.randomUUID());
        ApplicantProfile profile = new ApplicantProfile(user, "Test Applicant");
        ReflectionTestUtils.setField(profile, "id", UUID.randomUUID());
        return new Fixture(user, profile);
    }

    private static Fixture completeFixture() {
        Fixture fixture = fixture();
        ApplicantProfile profile = fixture.profile();
        profile.updateDetails(
                "Test Applicant",
                LocalDate.of(2000, 1, 1),
                "Bangladesh",
                "Bangladesh",
                "+8801700000000",
                COUNTRY,
                DegreeLevel.MASTER,
                "Computer Science",
                "Fall 2027",
                new BigDecimal("30000.00"),
                "GBP");
        profile.addEducation(new Education("BRAC University", DegreeLevel.BACHELOR,
                "Computer Science", "Bangladesh", LocalDate.of(2018, 1, 1),
                LocalDate.of(2022, 6, 1), new BigDecimal("3.80"), new BigDecimal("4.00")));
        profile.addLanguageTest(new LanguageTest(LanguageTestType.IELTS,
                new BigDecimal("7.50"), LocalDate.of(2026, 6, 1),
                LocalDate.of(2028, 6, 1)));
        profile.addWorkExperience(new WorkExperience("Acme Ltd", "Software Engineer",
                LocalDate.of(2022, 7, 1), null, true, null));
        return fixture;
    }

    private void stubProfile(Fixture fixture) {
        when(profileRepository.findByUserId(fixture.user().getId()))
                .thenReturn(Optional.of(fixture.profile()));
    }

    private void stubRequirement(VisaRequirement requirement) {
        when(visaRequirementRepository.findFirstByCountryIgnoreCase(COUNTRY))
                .thenReturn(Optional.of(requirement));
    }

    private static VisaRequirement requirement(Set<DocumentType> requiredDocuments) {
        return new VisaRequirement(COUNTRY, "Student Visa (Tier 4)",
                new BigDecimal("13347.00"), "GBP", requiredDocuments, 15, true, null);
    }

    private static Document document(User owner, DocumentType type, LocalDate expiry) {
        Document document = new Document(owner, type, "document.pdf", "application/pdf",
                2048, UUID.randomUUID() + ".pdf", expiry);
        ReflectionTestUtils.setField(document, "id", UUID.randomUUID());
        return document;
    }

    private Application stubLatestApplication(Fixture fixture) {
        University university = new University("King's College London", COUNTRY,
                "London", null, 10, null, true);
        ReflectionTestUtils.setField(university, "id", UUID.randomUUID());
        Program program = new Program(university, "MSc Computer Science",
                DegreeLevel.MASTER, "Computer Science", 12,
                new BigDecimal("24000.00"), "GBP", null, null, "Fall 2027",
                LocalDate.of(2027, 3, 1));
        ReflectionTestUtils.setField(program, "id", UUID.randomUUID());
        Application application = new Application(fixture.profile(), university, program,
                "Fall 2027");
        ReflectionTestUtils.setField(application, "id", UUID.randomUUID());
        Page<Application> page = new PageImpl<>(List.of(application));
        when(applicationRepository.findByProfileId(eq(fixture.profile().getId()),
                any(Pageable.class))).thenReturn(page);
        return application;
    }

    private void stubAssessment(Fixture fixture, Application application,
                                boolean planSaved, boolean passed) {
        ProofOfFundsAssessmentResponse response = new ProofOfFundsAssessmentResponse(
                application.getId(),
                "King's College London",
                "MSc Computer Science",
                COUNTRY,
                "GBP",
                1,
                planSaved,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                false,
                null,
                null,
                null,
                null,
                null,
                null,
                passed,
                passed ? "Pass." : "Fail.");
        when(financialService.assessProofOfFunds(fixture.user().getId(),
                application.getId())).thenReturn(response);
    }

    private static void replaceLanguageTest(ApplicantProfile profile,
                                            LanguageTest replacement) {
        List<LanguageTest> existing = List.copyOf(profile.getLanguageTests());
        existing.forEach(profile::removeLanguageTest);
        profile.addLanguageTest(replacement);
    }
}
