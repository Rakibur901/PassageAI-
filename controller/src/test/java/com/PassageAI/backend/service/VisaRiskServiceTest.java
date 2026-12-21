package com.PassageAI.backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.PassageAI.backend.dto.DocumentCheckResponse;
import com.PassageAI.backend.dto.DocumentCheckStatus;
import com.PassageAI.backend.dto.ProofOfFundsAssessmentResponse;
import com.PassageAI.backend.dto.RiskFactorResponse;
import com.PassageAI.backend.dto.VisaRiskResponse;
import com.PassageAI.backend.entity.ApplicantProfile;
import com.PassageAI.backend.entity.Application;
import com.PassageAI.backend.entity.DegreeLevel;
import com.PassageAI.backend.entity.Education;
import com.PassageAI.backend.entity.LanguageTest;
import com.PassageAI.backend.entity.LanguageTestType;
import com.PassageAI.backend.entity.Program;
import com.PassageAI.backend.entity.RiskFactor;
import com.PassageAI.backend.entity.RiskLevel;
import com.PassageAI.backend.entity.Role;
import com.PassageAI.backend.entity.University;
import com.PassageAI.backend.entity.User;
import com.PassageAI.backend.entity.VisaRiskAssessment;
import com.PassageAI.backend.entity.WorkExperience;
import com.PassageAI.backend.exception.ResourceNotFoundException;
import com.PassageAI.backend.repository.ApplicantProfileRepository;
import com.PassageAI.backend.repository.ApplicationRepository;
import com.PassageAI.backend.repository.VisaRiskAssessmentRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class VisaRiskServiceTest {

    private static final Clock CLOCK =
            Clock.fixed(Instant.parse("2026-12-21T08:00:00Z"), ZoneOffset.UTC);
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 21);
    private static final String COUNTRY = "United Kingdom";

    @Mock
    private VisaRiskAssessmentRepository assessmentRepository;

    @Mock
    private ApplicationRepository applicationRepository;

    @Mock
    private ApplicantProfileRepository profileRepository;

    @Mock
    private FinancialService financialService;

    @Mock
    private DocumentValidationService documentValidationService;

    private VisaRiskService service() {
        return new VisaRiskService(assessmentRepository, applicationRepository,
                profileRepository, financialService, documentValidationService, CLOCK);
    }

    // ---- risk level boundaries -------------------------------------------

    @Test
    void riskLevelBoundariesAreLow0To24Medium25To54AndHigh55To100() {
        assertThat(VisaRiskService.levelFor(0)).isEqualTo(RiskLevel.LOW);
        assertThat(VisaRiskService.levelFor(24)).isEqualTo(RiskLevel.LOW);
        assertThat(VisaRiskService.levelFor(25)).isEqualTo(RiskLevel.MEDIUM);
        assertThat(VisaRiskService.levelFor(54)).isEqualTo(RiskLevel.MEDIUM);
        assertThat(VisaRiskService.levelFor(55)).isEqualTo(RiskLevel.HIGH);
        assertThat(VisaRiskService.levelFor(100)).isEqualTo(RiskLevel.HIGH);
        assertThat(VisaRiskService.levelFor(-5)).isEqualTo(RiskLevel.LOW);
        assertThat(VisaRiskService.levelFor(120)).isEqualTo(RiskLevel.HIGH);
    }

    // ---- overall result ---------------------------------------------------

    @Test
    void aCleanApplicationScoresZeroAndStoresAMaintenanceRecommendation() {
        Fixture fixture = completeFixture();
        stubOwnedApplication(fixture);
        stubFunds(fixture, true, true);
        stubDocuments(fixture, DocumentCheckStatus.COMPLETE, 2, 0, 0);
        stubSave();

        VisaRiskResponse response = service().assess(
                fixture.user().getId(), fixture.application().getId());

        assertThat(response.riskScore()).isZero();
        assertThat(response.riskLevel()).isEqualTo(RiskLevel.LOW);
        assertThat(response.riskFactors()).isEmpty();
        assertThat(response.recommendations())
                .contains("No major visa risk factors found");
        assertThat(response.assessedAt()).isEqualTo(Instant.now(CLOCK));
        assertThat(response.universityName()).isEqualTo("King's College London");
        assertThat(response.programName()).isEqualTo("MSc Computer Science");

        ArgumentCaptor<VisaRiskAssessment> captor =
                ArgumentCaptor.forClass(VisaRiskAssessment.class);
        verify(assessmentRepository).save(captor.capture());
        VisaRiskAssessment saved = captor.getValue();
        assertThat(saved.getRiskScore()).isZero();
        assertThat(saved.getRiskLevel()).isEqualTo(RiskLevel.LOW);
        assertThat(saved.getRiskFactors()).isEmpty();
        assertThat(saved.getAssessedAt()).isEqualTo(Instant.now(CLOCK));
    }

    @Test
    void everythingWrongScores100WithEveryFactorInOrder() {
        Fixture fixture = completeFixture();
        clearEducations(fixture.profile());
        clearWork(fixture.profile());
        clearLanguage(fixture.profile());
        setIdentity(fixture.profile(), "Bangladesh", "United Kingdom");
        stubOwnedApplication(fixture);
        stubFunds(fixture, true, false);
        stubDocuments(fixture, DocumentCheckStatus.MISSING_DOCUMENTS, 2, 2, 0);
        stubSave();

        VisaRiskResponse response = service().assess(
                fixture.user().getId(), fixture.application().getId());

        assertThat(response.riskScore()).isEqualTo(100);
        assertThat(response.riskLevel()).isEqualTo(RiskLevel.HIGH);
        assertThat(response.riskFactors())
                .extracting(RiskFactorResponse::category)
                .containsExactly("FUNDS", "DOCUMENTS", "STUDY_GAP", "TIES", "LANGUAGE");
        assertThat(response.riskFactors())
                .extracting(RiskFactorResponse::severity)
                .containsExactly(RiskLevel.HIGH, RiskLevel.HIGH, RiskLevel.MEDIUM,
                        RiskLevel.MEDIUM, RiskLevel.MEDIUM);
    }

    // ---- funds ------------------------------------------------------------

    @Test
    void anUnsavedFinancialPlanAddsFifteenFundsPoints() {
        Fixture fixture = completeFixture();
        stubOwnedApplication(fixture);
        stubFunds(fixture, false, false);
        stubDocuments(fixture, DocumentCheckStatus.COMPLETE, 2, 0, 0);
        stubSave();

        VisaRiskResponse response = service().assess(
                fixture.user().getId(), fixture.application().getId());

        assertThat(response.riskScore()).isEqualTo(15);
        assertThat(response.riskLevel()).isEqualTo(RiskLevel.LOW);
        assertThat(response.riskFactors()).singleElement()
                .satisfies(factor -> {
                    assertThat(factor.category()).isEqualTo("FUNDS");
                    assertThat(factor.severity()).isEqualTo(RiskLevel.MEDIUM);
                });
        assertThat(response.recommendations()).contains("Save your financial plan");
    }

    @Test
    void aFailedProofOfFundsAddsThirtyFundsPoints() {
        Fixture fixture = completeFixture();
        stubOwnedApplication(fixture);
        stubFunds(fixture, true, false);
        stubDocuments(fixture, DocumentCheckStatus.COMPLETE, 2, 0, 0);
        stubSave();

        VisaRiskResponse response = service().assess(
                fixture.user().getId(), fixture.application().getId());

        assertThat(response.riskScore()).isEqualTo(30);
        assertThat(response.riskLevel()).isEqualTo(RiskLevel.MEDIUM);
        assertThat(response.riskFactors()).singleElement()
                .satisfies(factor -> {
                    assertThat(factor.category()).isEqualTo("FUNDS");
                    assertThat(factor.severity()).isEqualTo(RiskLevel.HIGH);
                });
        assertThat(response.recommendations()).contains("Cover the funding gap");
    }

    // ---- documents --------------------------------------------------------

    @Test
    void completeDocumentsAddNoPoints() {
        Fixture fixture = completeFixture();
        stubOwnedApplication(fixture);
        stubFunds(fixture, true, true);
        stubDocuments(fixture, DocumentCheckStatus.COMPLETE, 3, 0, 0);
        stubSave();

        VisaRiskResponse response = service().assess(
                fixture.user().getId(), fixture.application().getId());

        assertThat(response.riskScore()).isZero();
        assertThat(response.riskFactors()).isEmpty();
    }

    @Test
    void allRequiredDocumentsMissingAddsTwentyFivePoints() {
        Fixture fixture = completeFixture();
        stubOwnedApplication(fixture);
        stubFunds(fixture, true, true);
        stubDocuments(fixture, DocumentCheckStatus.MISSING_DOCUMENTS, 2, 2, 0);
        stubSave();

        VisaRiskResponse response = service().assess(
                fixture.user().getId(), fixture.application().getId());

        assertThat(response.riskScore()).isEqualTo(25);
        assertThat(response.riskLevel()).isEqualTo(RiskLevel.MEDIUM);
        assertThat(response.riskFactors()).singleElement()
                .satisfies(factor -> {
                    assertThat(factor.category()).isEqualTo("DOCUMENTS");
                    assertThat(factor.severity()).isEqualTo(RiskLevel.HIGH);
                    assertThat(factor.description()).contains("2 of 2");
                });
    }

    @Test
    void partiallyMissingDocumentsRoundThePoints() {
        Fixture fixture = completeFixture();
        stubOwnedApplication(fixture);
        stubFunds(fixture, true, true);
        stubDocuments(fixture, DocumentCheckStatus.MISSING_DOCUMENTS, 3, 1, 0);
        stubSave();

        VisaRiskResponse response = service().assess(
                fixture.user().getId(), fixture.application().getId());

        // 1 of 3 missing = round(8.33) = 8 points.
        assertThat(response.riskScore()).isEqualTo(8);
        assertThat(response.riskLevel()).isEqualTo(RiskLevel.LOW);
        assertThat(response.riskFactors()).singleElement()
                .satisfies(factor -> {
                    assertThat(factor.severity()).isEqualTo(RiskLevel.LOW);
                    assertThat(factor.description()).contains("1 of 3 required documents");
                });
    }

    @Test
    void anInvalidDocumentAddsFivePoints() {
        Fixture fixture = completeFixture();
        stubOwnedApplication(fixture);
        stubFunds(fixture, true, true);
        stubDocuments(fixture, DocumentCheckStatus.NEEDS_ATTENTION, 2, 0, 1);
        stubSave();

        VisaRiskResponse response = service().assess(
                fixture.user().getId(), fixture.application().getId());

        assertThat(response.riskScore()).isEqualTo(5);
        assertThat(response.riskLevel()).isEqualTo(RiskLevel.LOW);
        assertThat(response.riskFactors()).singleElement()
                .satisfies(factor -> {
                    assertThat(factor.severity()).isEqualTo(RiskLevel.LOW);
                    assertThat(factor.description()).contains("invalid or expired");
                });
    }

    @Test
    void theInvalidDocumentPenaltyIsCappedAtTwentyFivePoints() {
        Fixture fixture = completeFixture();
        stubOwnedApplication(fixture);
        stubFunds(fixture, true, true);
        stubDocuments(fixture, DocumentCheckStatus.NEEDS_ATTENTION, 1, 1, 1);
        stubSave();

        VisaRiskResponse response = service().assess(
                fixture.user().getId(), fixture.application().getId());

        assertThat(response.riskScore()).isEqualTo(25);
        assertThat(response.riskFactors()).singleElement()
                .satisfies(factor -> assertThat(factor.severity())
                        .isEqualTo(RiskLevel.HIGH));
    }

    @Test
    void noDocumentRequirementIsUnknownAndAddsFifteenPoints() {
        Fixture fixture = completeFixture();
        stubOwnedApplication(fixture);
        stubFunds(fixture, true, true);
        stubDocuments(fixture, DocumentCheckStatus.NO_REQUIREMENTS, 0, 0, 0);
        stubSave();

        VisaRiskResponse response = service().assess(
                fixture.user().getId(), fixture.application().getId());

        assertThat(response.riskScore()).isEqualTo(15);
        assertThat(response.riskFactors()).singleElement()
                .satisfies(factor -> {
                    assertThat(factor.category()).isEqualTo("DOCUMENTS");
                    assertThat(factor.severity()).isEqualTo(RiskLevel.MEDIUM);
                });
    }

    // ---- study gap --------------------------------------------------------

    @Test
    void noEducationAddsFifteenStudyGapPoints() {
        Fixture fixture = completeFixture();
        clearEducations(fixture.profile());
        stubOwnedApplication(fixture);
        stubCleanFundsAndDocuments(fixture);
        stubSave();

        VisaRiskResponse response = service().assess(
                fixture.user().getId(), fixture.application().getId());

        assertThat(response.riskScore()).isEqualTo(15);
        assertThat(response.riskFactors()).singleElement()
                .satisfies(factor -> {
                    assertThat(factor.category()).isEqualTo("STUDY_GAP");
                    assertThat(factor.severity()).isEqualTo(RiskLevel.MEDIUM);
                });
    }

    @Test
    void anOldEducationWithoutLaterWorkAddsFifteenStudyGapPoints() {
        Fixture fixture = completeFixture();
        clearWork(fixture.profile());
        fixture.profile().addWorkExperience(new WorkExperience(
                "Acme Ltd", "Intern", LocalDate.of(2021, 1, 1),
                LocalDate.of(2022, 5, 1), false, null));
        stubOwnedApplication(fixture);
        stubCleanFundsAndDocuments(fixture);
        stubSave();

        VisaRiskResponse response = service().assess(
                fixture.user().getId(), fixture.application().getId());

        assertThat(response.riskScore()).isEqualTo(15);
        assertThat(response.riskFactors()).singleElement()
                .satisfies(factor -> assertThat(factor.category())
                        .isEqualTo("STUDY_GAP"));
    }

    @Test
    void workStartingAfterTheLastEducationClosesTheStudyGap() {
        Fixture fixture = completeFixture();
        stubOwnedApplication(fixture);
        stubCleanFundsAndDocuments(fixture);
        stubSave();

        VisaRiskResponse response = service().assess(
                fixture.user().getId(), fixture.application().getId());

        assertThat(response.riskScore()).isZero();
        assertThat(response.riskFactors()).isEmpty();
    }

    @Test
    void recentEducationIsNotAStudyGap() {
        Fixture fixture = completeFixture();
        replaceEducation(fixture.profile(), LocalDate.of(2025, 1, 1));
        stubOwnedApplication(fixture);
        stubCleanFundsAndDocuments(fixture);
        stubSave();

        VisaRiskResponse response = service().assess(
                fixture.user().getId(), fixture.application().getId());

        assertThat(response.riskScore()).isZero();
    }

    @Test
    void ongoingEducationIsNotAStudyGap() {
        Fixture fixture = completeFixture();
        replaceEducation(fixture.profile(), null);
        stubOwnedApplication(fixture);
        stubCleanFundsAndDocuments(fixture);
        stubSave();

        VisaRiskResponse response = service().assess(
                fixture.user().getId(), fixture.application().getId());

        assertThat(response.riskScore()).isZero();
    }

    // ---- ties -------------------------------------------------------------

    @Test
    void noWorkExperienceAddsTenTiesPoints() {
        Fixture fixture = completeFixture();
        replaceEducation(fixture.profile(), LocalDate.of(2025, 1, 1));
        clearWork(fixture.profile());
        stubOwnedApplication(fixture);
        stubCleanFundsAndDocuments(fixture);
        stubSave();

        VisaRiskResponse response = service().assess(
                fixture.user().getId(), fixture.application().getId());

        assertThat(response.riskScore()).isEqualTo(10);
        assertThat(response.riskLevel()).isEqualTo(RiskLevel.LOW);
        assertThat(response.riskFactors()).singleElement()
                .satisfies(factor -> {
                    assertThat(factor.category()).isEqualTo("TIES");
                    assertThat(factor.severity()).isEqualTo(RiskLevel.MEDIUM);
                });
    }

    @Test
    void nationalityDifferentFromResidenceAddsFiveTiesPoints() {
        Fixture fixture = completeFixture();
        setIdentity(fixture.profile(), "Bangladesh", "United Kingdom");
        stubOwnedApplication(fixture);
        stubCleanFundsAndDocuments(fixture);
        stubSave();

        VisaRiskResponse response = service().assess(
                fixture.user().getId(), fixture.application().getId());

        assertThat(response.riskScore()).isEqualTo(5);
        assertThat(response.riskFactors()).singleElement()
                .satisfies(factor -> {
                    assertThat(factor.category()).isEqualTo("TIES");
                    assertThat(factor.severity()).isEqualTo(RiskLevel.LOW);
                });
    }

    @Test
    void missingNationalityAddsFiveTiesPoints() {
        Fixture fixture = completeFixture();
        setIdentity(fixture.profile(), null, "Bangladesh");
        stubOwnedApplication(fixture);
        stubCleanFundsAndDocuments(fixture);
        stubSave();

        VisaRiskResponse response = service().assess(
                fixture.user().getId(), fixture.application().getId());

        assertThat(response.riskScore()).isEqualTo(5);
        assertThat(response.riskFactors()).singleElement()
                .satisfies(factor -> assertThat(factor.category())
                        .isEqualTo("TIES"));
    }

    @Test
    void noWorkAndAMismatchedNationalityAddFifteenTiesPoints() {
        Fixture fixture = completeFixture();
        replaceEducation(fixture.profile(), LocalDate.of(2025, 1, 1));
        clearWork(fixture.profile());
        setIdentity(fixture.profile(), "Bangladesh", "United Kingdom");
        stubOwnedApplication(fixture);
        stubCleanFundsAndDocuments(fixture);
        stubSave();

        VisaRiskResponse response = service().assess(
                fixture.user().getId(), fixture.application().getId());

        assertThat(response.riskScore()).isEqualTo(15);
        assertThat(response.riskFactors()).singleElement()
                .satisfies(factor -> {
                    assertThat(factor.category()).isEqualTo("TIES");
                    assertThat(factor.severity()).isEqualTo(RiskLevel.MEDIUM);
                });
    }

    // ---- language ---------------------------------------------------------

    @Test
    void noLanguageTestAddsFifteenLanguagePoints() {
        Fixture fixture = completeFixture();
        clearLanguage(fixture.profile());
        stubOwnedApplication(fixture);
        stubCleanFundsAndDocuments(fixture);
        stubSave();

        VisaRiskResponse response = service().assess(
                fixture.user().getId(), fixture.application().getId());

        assertThat(response.riskScore()).isEqualTo(15);
        assertThat(response.riskFactors()).singleElement()
                .satisfies(factor -> {
                    assertThat(factor.category()).isEqualTo("LANGUAGE");
                    assertThat(factor.severity()).isEqualTo(RiskLevel.MEDIUM);
                });
    }

    @Test
    void onlyExpiredLanguageTestsAddTenLanguagePoints() {
        Fixture fixture = completeFixture();
        replaceLanguageTest(fixture.profile(),
                new LanguageTest(LanguageTestType.IELTS, new BigDecimal("7.50"),
                        LocalDate.of(2024, 1, 1), TODAY.minusDays(1)));
        stubOwnedApplication(fixture);
        stubCleanFundsAndDocuments(fixture);
        stubSave();

        VisaRiskResponse response = service().assess(
                fixture.user().getId(), fixture.application().getId());

        assertThat(response.riskScore()).isEqualTo(10);
        assertThat(response.riskFactors()).singleElement()
                .satisfies(factor -> {
                    assertThat(factor.category()).isEqualTo("LANGUAGE");
                    assertThat(factor.severity()).isEqualTo(RiskLevel.MEDIUM);
                });
    }

    @Test
    void aCurrentLanguageTestAddsNoPoints() {
        Fixture fixture = completeFixture();
        stubOwnedApplication(fixture);
        stubCleanFundsAndDocuments(fixture);
        stubSave();

        VisaRiskResponse response = service().assess(
                fixture.user().getId(), fixture.application().getId());

        assertThat(response.riskScore()).isZero();
    }

    @Test
    void aLanguageTestWithoutAnExpiryDateIsCurrent() {
        Fixture fixture = completeFixture();
        replaceLanguageTest(fixture.profile(),
                new LanguageTest(LanguageTestType.IELTS, new BigDecimal("7.50"),
                        LocalDate.of(2020, 1, 1), null));
        stubOwnedApplication(fixture);
        stubCleanFundsAndDocuments(fixture);
        stubSave();

        VisaRiskResponse response = service().assess(
                fixture.user().getId(), fixture.application().getId());

        assertThat(response.riskScore()).isZero();
    }

    // ---- ownership and latest --------------------------------------------

    @Test
    void anotherApplicantsApplicationIsNotFound() {
        Fixture fixture = fixture();
        UUID applicationId = UUID.randomUUID();
        when(profileRepository.findByUserId(fixture.user().getId()))
                .thenReturn(Optional.of(fixture.profile()));
        when(applicationRepository.findByIdAndProfileId(
                applicationId, fixture.profile().getId()))
                .thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> service().assess(fixture.user().getId(), applicationId));

        assertThat(exception.getMessage()).isEqualTo("Application not found");
        verifyNoInteractions(assessmentRepository, financialService,
                documentValidationService);
    }

    @Test
    void aCallerWithoutAProfileIsNotFound() {
        UUID userId = UUID.randomUUID();
        when(profileRepository.findByUserId(userId)).thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> service().assess(userId, UUID.randomUUID()));

        assertThat(exception.getMessage()).isEqualTo("Application not found");
        verifyNoInteractions(applicationRepository, assessmentRepository,
                financialService, documentValidationService);
    }

    @Test
    void latestWithoutAnAssessmentIsNotFound() {
        Fixture fixture = completeFixture();
        stubOwnedApplication(fixture);
        when(assessmentRepository.findFirstByApplicationIdOrderByAssessedAtDesc(
                fixture.application().getId())).thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> service().latest(fixture.user().getId(),
                        fixture.application().getId()));

        assertThat(exception.getMessage()).isEqualTo("No assessment yet");
    }

    @Test
    void latestReturnsTheNewestSavedAssessment() {
        Fixture fixture = completeFixture();
        stubOwnedApplication(fixture);
        VisaRiskAssessment assessment = new VisaRiskAssessment(
                fixture.application(), 42, RiskLevel.MEDIUM,
                List.of(new RiskFactor("FUNDS", "Funding shortfall", RiskLevel.HIGH)),
                "Add funds.", Instant.parse("2026-12-20T09:30:00Z"));
        ReflectionTestUtils.setField(assessment, "id", UUID.randomUUID());
        when(assessmentRepository.findFirstByApplicationIdOrderByAssessedAtDesc(
                fixture.application().getId())).thenReturn(Optional.of(assessment));

        VisaRiskResponse response = service().latest(
                fixture.user().getId(), fixture.application().getId());

        assertThat(response.id()).isEqualTo(assessment.getId());
        assertThat(response.applicationId()).isEqualTo(fixture.application().getId());
        assertThat(response.riskScore()).isEqualTo(42);
        assertThat(response.riskLevel()).isEqualTo(RiskLevel.MEDIUM);
        assertThat(response.riskFactors()).singleElement()
                .satisfies(factor -> {
                    assertThat(factor.category()).isEqualTo("FUNDS");
                    assertThat(factor.severity()).isEqualTo(RiskLevel.HIGH);
                });
        assertThat(response.recommendations()).isEqualTo("Add funds.");
        assertThat(response.assessedAt())
                .isEqualTo(Instant.parse("2026-12-20T09:30:00Z"));
    }

    // ---- helpers ----------------------------------------------------------

    private record Fixture(User user, ApplicantProfile profile, Application application) {
    }

    private static Fixture fixture() {
        User user = new User("applicant@example.com", "hash", Role.APPLICANT);
        ReflectionTestUtils.setField(user, "id", UUID.randomUUID());
        ApplicantProfile profile = new ApplicantProfile(user, "Test Applicant");
        ReflectionTestUtils.setField(profile, "id", UUID.randomUUID());
        University university = new University("King's College London", COUNTRY,
                "London", null, 10, null, true);
        ReflectionTestUtils.setField(university, "id", UUID.randomUUID());
        Program program = new Program(university, "MSc Computer Science",
                DegreeLevel.MASTER, "Computer Science", 12,
                new BigDecimal("24000.00"), "GBP", null, null, "Fall 2027",
                LocalDate.of(2027, 3, 1));
        ReflectionTestUtils.setField(program, "id", UUID.randomUUID());
        Application application = new Application(profile, university, program,
                "Fall 2027");
        ReflectionTestUtils.setField(application, "id", UUID.randomUUID());
        return new Fixture(user, profile, application);
    }

    private static Fixture completeFixture() {
        Fixture fixture = fixture();
        ApplicantProfile profile = fixture.profile();
        setIdentity(profile, "Bangladesh", "Bangladesh");
        profile.addEducation(new Education("BRAC University", DegreeLevel.BACHELOR,
                "Computer Science", "Bangladesh", LocalDate.of(2018, 1, 1),
                LocalDate.of(2022, 6, 1), new BigDecimal("3.80"),
                new BigDecimal("4.00")));
        profile.addWorkExperience(new WorkExperience("Acme Ltd", "Software Engineer",
                LocalDate.of(2022, 7, 1), null, true, null));
        profile.addLanguageTest(new LanguageTest(LanguageTestType.IELTS,
                new BigDecimal("7.50"), LocalDate.of(2026, 6, 1),
                LocalDate.of(2028, 6, 1)));
        return fixture;
    }

    private void stubOwnedApplication(Fixture fixture) {
        when(profileRepository.findByUserId(fixture.user().getId()))
                .thenReturn(Optional.of(fixture.profile()));
        when(applicationRepository.findByIdAndProfileId(
                fixture.application().getId(), fixture.profile().getId()))
                .thenReturn(Optional.of(fixture.application()));
    }

    private void stubCleanFundsAndDocuments(Fixture fixture) {
        stubFunds(fixture, true, true);
        stubDocuments(fixture, DocumentCheckStatus.COMPLETE, 2, 0, 0);
    }

    private void stubFunds(Fixture fixture, boolean planSaved, boolean passed) {
        when(financialService.assessProofOfFunds(
                fixture.user().getId(), fixture.application().getId()))
                .thenReturn(fundsResponse(fixture.application(), planSaved, passed));
    }

    private void stubDocuments(Fixture fixture, DocumentCheckStatus status,
                               int required, int missing, int invalid) {
        when(documentValidationService.check(
                fixture.user().getId(), fixture.application().getId()))
                .thenReturn(new DocumentCheckResponse(
                        fixture.application().getId(),
                        "King's College London",
                        "MSc Computer Science",
                        COUNTRY,
                        "Student visa",
                        status,
                        "Document checklist summary.",
                        required,
                        required - missing,
                        missing,
                        invalid,
                        0,
                        List.of(),
                        List.of()));
    }

    private void stubSave() {
        when(assessmentRepository.save(any(VisaRiskAssessment.class)))
                .thenAnswer(invocation -> {
                    VisaRiskAssessment saved = invocation.getArgument(0);
                    ReflectionTestUtils.setField(saved, "id", UUID.randomUUID());
                    return saved;
                });
    }

    private static ProofOfFundsAssessmentResponse fundsResponse(
            Application application, boolean planSaved, boolean passed) {
        return new ProofOfFundsAssessmentResponse(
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
                true,
                "Student visa",
                "GBP",
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                true,
                passed,
                passed ? "Pass." : "Fail.");
    }

    private static void setIdentity(ApplicantProfile profile,
                                    String nationality, String residence) {
        profile.updateDetails(
                "Test Applicant",
                LocalDate.of(2000, 1, 1),
                nationality,
                residence,
                "+8801700000000",
                COUNTRY,
                DegreeLevel.MASTER,
                "Computer Science",
                "Fall 2027",
                new BigDecimal("30000.00"),
                "GBP");
    }

    private static void clearEducations(ApplicantProfile profile) {
        List.copyOf(profile.getEducations()).forEach(profile::removeEducation);
    }

    private static void clearWork(ApplicantProfile profile) {
        List.copyOf(profile.getWorkExperiences())
                .forEach(profile::removeWorkExperience);
    }

    private static void clearLanguage(ApplicantProfile profile) {
        List.copyOf(profile.getLanguageTests())
                .forEach(profile::removeLanguageTest);
    }

    private static void replaceEducation(ApplicantProfile profile, LocalDate endDate) {
        clearEducations(profile);
        profile.addEducation(new Education("BRAC University", DegreeLevel.BACHELOR,
                "Computer Science", "Bangladesh", LocalDate.of(2018, 1, 1),
                endDate, new BigDecimal("3.80"), new BigDecimal("4.00")));
    }

    private static void replaceLanguageTest(ApplicantProfile profile,
                                            LanguageTest replacement) {
        clearLanguage(profile);
        profile.addLanguageTest(replacement);
    }
}
