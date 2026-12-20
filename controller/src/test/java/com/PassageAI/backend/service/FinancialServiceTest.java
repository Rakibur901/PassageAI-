package com.PassageAI.backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.PassageAI.backend.dto.FinancialPlanResponse;
import com.PassageAI.backend.dto.ProofOfFundsAssessmentResponse;
import com.PassageAI.backend.dto.SaveFinancialPlanRequest;
import com.PassageAI.backend.entity.ApplicantProfile;
import com.PassageAI.backend.entity.Application;
import com.PassageAI.backend.entity.DegreeLevel;
import com.PassageAI.backend.entity.FinancialPlan;
import com.PassageAI.backend.entity.Program;
import com.PassageAI.backend.entity.Role;
import com.PassageAI.backend.entity.University;
import com.PassageAI.backend.entity.User;
import com.PassageAI.backend.entity.VisaRequirement;
import com.PassageAI.backend.exception.ResourceNotFoundException;
import com.PassageAI.backend.repository.ApplicantProfileRepository;
import com.PassageAI.backend.repository.ApplicationRepository;
import com.PassageAI.backend.repository.FinancialPlanRepository;
import com.PassageAI.backend.repository.VisaRequirementRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class FinancialServiceTest {

    @Mock
    private FinancialPlanRepository financialPlanRepository;

    @Mock
    private ApplicationRepository applicationRepository;

    @Mock
    private ApplicantProfileRepository profileRepository;

    @Mock
    private VisaRequirementRepository visaRequirementRepository;

    @InjectMocks
    private FinancialService financialService;

    @Test
    void getPlanReturnsADraftPrefilledFromTheProgramWhenNoneIsSaved() {
        Fixture fixture = fixture();
        stubOwnedApplication(fixture);
        when(financialPlanRepository.findByApplicationId(fixture.application().getId()))
                .thenReturn(Optional.empty());

        FinancialPlanResponse response = financialService.getPlan(
                fixture.user().getId(), fixture.application().getId());

        assertThat(response.saved()).isFalse();
        assertThat(response.id()).isNull();
        assertThat(response.applicationId()).isEqualTo(fixture.application().getId());
        assertThat(response.universityName()).isEqualTo("King's College London");
        assertThat(response.programName()).isEqualTo("MSc Computer Science");
        assertThat(response.currency()).isEqualTo("GBP");
        assertThat(response.durationYears()).isEqualTo(1);
        assertThat(response.tuitionPerYear()).isEqualByComparingTo("24000.00");
        assertThat(response.totalEstimatedCost()).isEqualByComparingTo("24000.00");
        assertThat(response.fundingGap()).isEqualByComparingTo("24000.00");
        verify(financialPlanRepository, never()).save(any(FinancialPlan.class));
    }

    @Test
    void getPlanReturnsTheSavedPlanWithCalculatedTotalAndGap() {
        Fixture fixture = fixture();
        stubOwnedApplication(fixture);
        FinancialPlan plan = savedPlan(fixture.application());
        plan.update("GBP", 2, new BigDecimal("24000.00"),
                new BigDecimal("10000.00"), new BigDecimal("1000.00"),
                new BigDecimal("6000.00"), new BigDecimal("600.00"),
                new BigDecimal("500.00"), new BigDecimal("900.00"),
                new BigDecimal("15000.00"), new BigDecimal("5000.00"));
        when(financialPlanRepository.findByApplicationId(fixture.application().getId()))
                .thenReturn(Optional.of(plan));

        FinancialPlanResponse response = financialService.getPlan(
                fixture.user().getId(), fixture.application().getId());

        assertThat(response.saved()).isTrue();
        assertThat(response.id()).isEqualTo(plan.getId());
        assertThat(response.totalEstimatedCost()).isEqualTo(new BigDecimal("67000.00"));
        assertThat(response.fundingGap()).isEqualTo(new BigDecimal("47000.00"));
    }

    @Test
    void getPlanRejectsAnApplicationTheCallerDoesNotOwn() {
        Fixture fixture = fixture();
        UUID applicationId = UUID.randomUUID();
        when(profileRepository.findByUserId(fixture.user().getId()))
                .thenReturn(Optional.of(fixture.profile()));
        when(applicationRepository.findByIdAndProfileId(applicationId, fixture.profile().getId()))
                .thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class,
                () -> financialService.getPlan(fixture.user().getId(), applicationId));

        assertThat(exception.getMessage()).isEqualTo("Application not found");
        verifyNoInteractions(financialPlanRepository);
    }

    @Test
    void getPlanRejectsACallerWithoutAProfile() {
        when(profileRepository.findByUserId(any())).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> financialService.getPlan(UUID.randomUUID(), UUID.randomUUID()));

        verifyNoInteractions(applicationRepository, financialPlanRepository);
    }

    @Test
    void savePlanCreatesAPlanWhenNoneExists() {
        Fixture fixture = fixture();
        stubOwnedApplication(fixture);
        when(financialPlanRepository.findByApplicationId(fixture.application().getId()))
                .thenReturn(Optional.empty());
        when(financialPlanRepository.save(any(FinancialPlan.class))).thenAnswer(invocation -> {
            FinancialPlan saved = invocation.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", UUID.randomUUID());
            return saved;
        });

        FinancialPlanResponse response = financialService.savePlan(
                fixture.user().getId(), fixture.application().getId(),
                request("gbp", 2, "24000.00"));

        assertThat(response.saved()).isTrue();
        assertThat(response.id()).isNotNull();
        assertThat(response.currency()).isEqualTo("GBP");
        assertThat(response.durationYears()).isEqualTo(2);
        assertThat(response.accommodation()).isEqualByComparingTo("10000.00");
        assertThat(response.totalEstimatedCost()).isEqualTo(new BigDecimal("58000.00"));
        assertThat(response.fundingGap()).isEqualTo(new BigDecimal("53000.00"));
        verify(financialPlanRepository).save(any(FinancialPlan.class));
    }

    @Test
    void savePlanReplacesTheExistingPlanInsteadOfCreatingASecondOne() {
        Fixture fixture = fixture();
        stubOwnedApplication(fixture);
        FinancialPlan existing = savedPlan(fixture.application());
        when(financialPlanRepository.findByApplicationId(fixture.application().getId()))
                .thenReturn(Optional.of(existing));
        when(financialPlanRepository.save(existing)).thenReturn(existing);

        FinancialPlanResponse response = financialService.savePlan(
                fixture.user().getId(), fixture.application().getId(),
                request("usd", 3, "30000.00"));

        assertThat(response.id()).isEqualTo(existing.getId());
        assertThat(response.currency()).isEqualTo("USD");
        assertThat(response.durationYears()).isEqualTo(3);
        assertThat(response.tuitionPerYear()).isEqualByComparingTo("30000.00");
        assertThat(response.accommodation()).isEqualByComparingTo("10000.00");
        assertThat(response.totalEstimatedCost()).isEqualTo(new BigDecimal("100000.00"));
        assertThat(response.fundingGap()).isEqualTo(new BigDecimal("95000.00"));
        verify(financialPlanRepository).save(existing);
    }

    @Test
    void savePlanRejectsAnApplicationTheCallerDoesNotOwn() {
        Fixture fixture = fixture();
        UUID applicationId = UUID.randomUUID();
        when(profileRepository.findByUserId(fixture.user().getId()))
                .thenReturn(Optional.of(fixture.profile()));
        when(applicationRepository.findByIdAndProfileId(applicationId, fixture.profile().getId()))
                .thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class,
                () -> financialService.savePlan(fixture.user().getId(), applicationId,
                        request("GBP", 1, "1000.00")));

        assertThat(exception.getMessage()).isEqualTo("Application not found");
        verifyNoInteractions(financialPlanRepository);
    }

    @Test
    void assessProofOfFundsPassesWhenFundingCoversThePlanAndVisaMinimum() {
        Fixture fixture = fixture();
        stubOwnedApplication(fixture);
        FinancialPlan plan = savedPlan(fixture.application());
        plan.update("GBP", 2, new BigDecimal("20000.00"),
                new BigDecimal("0.00"), new BigDecimal("0.00"),
                new BigDecimal("4000.00"), new BigDecimal("0.00"),
                new BigDecimal("0.00"), new BigDecimal("0.00"),
                new BigDecimal("30000.00"), new BigDecimal("20000.00"));
        VisaRequirement requirement = visaRequirement("GBP", "20000.00");
        when(financialPlanRepository.findByApplicationId(fixture.application().getId()))
                .thenReturn(Optional.of(plan));
        when(visaRequirementRepository.findFirstByCountryIgnoreCase("United Kingdom"))
                .thenReturn(Optional.of(requirement));

        ProofOfFundsAssessmentResponse response = financialService.assessProofOfFunds(
                fixture.user().getId(), fixture.application().getId());

        assertThat(response.planSaved()).isTrue();
        assertThat(response.totalEstimatedCost()).isEqualTo(new BigDecimal("44000.00"));
        assertThat(response.availableFunds()).isEqualByComparingTo("30000.00");
        assertThat(response.scholarshipAmount()).isEqualByComparingTo("20000.00");
        assertThat(response.totalFunding()).isEqualTo(new BigDecimal("50000.00"));
        assertThat(response.fundingGap()).isEqualTo(new BigDecimal("0.00"));
        assertThat(response.visaRequirementFound()).isTrue();
        assertThat(response.visaType()).isEqualTo("Student visa");
        assertThat(response.visaCurrency()).isEqualTo("GBP");
        assertThat(response.visaMinimumPerYear()).isEqualByComparingTo("20000.00");
        assertThat(response.visaMinimumTotal()).isEqualTo(new BigDecimal("40000.00"));
        assertThat(response.visaFundingGap()).isEqualTo(new BigDecimal("0.00"));
        assertThat(response.meetsVisaMinimum()).isTrue();
        assertThat(response.passed()).isTrue();
        assertThat(response.summary()).startsWith("Pass.");
    }

    @Test
    void assessProofOfFundsFailsWhenThePlanIsCoveredButTheVisaMinimumIsNot() {
        Fixture fixture = fixture();
        stubOwnedApplication(fixture);
        FinancialPlan plan = savedPlan(fixture.application());
        plan.update("GBP", 2, new BigDecimal("10000.00"),
                null, null, null, null, null, null,
                new BigDecimal("24000.00"), null);
        when(financialPlanRepository.findByApplicationId(fixture.application().getId()))
                .thenReturn(Optional.of(plan));
        when(visaRequirementRepository.findFirstByCountryIgnoreCase("United Kingdom"))
                .thenReturn(Optional.of(visaRequirement("GBP", "15000.00")));

        ProofOfFundsAssessmentResponse response = financialService.assessProofOfFunds(
                fixture.user().getId(), fixture.application().getId());

        assertThat(response.fundingGap()).isEqualTo(new BigDecimal("0.00"));
        assertThat(response.visaMinimumTotal()).isEqualTo(new BigDecimal("30000.00"));
        assertThat(response.visaFundingGap()).isEqualTo(new BigDecimal("6000.00"));
        assertThat(response.meetsVisaMinimum()).isFalse();
        assertThat(response.passed()).isFalse();
        assertThat(response.summary()).startsWith("Fail.")
                .contains("GBP 6000.00 against the visa minimum");
    }

    @Test
    void assessProofOfFundsFailsWhenThePlanIsShortEvenIfTheVisaMinimumIsCovered() {
        Fixture fixture = fixture();
        stubOwnedApplication(fixture);
        FinancialPlan plan = savedPlan(fixture.application());
        plan.update("GBP", 2, new BigDecimal("10000.00"),
                null, null, null, null, null, null,
                new BigDecimal("15000.00"), null);
        when(financialPlanRepository.findByApplicationId(fixture.application().getId()))
                .thenReturn(Optional.of(plan));
        when(visaRequirementRepository.findFirstByCountryIgnoreCase("United Kingdom"))
                .thenReturn(Optional.of(visaRequirement("GBP", "5000.00")));

        ProofOfFundsAssessmentResponse response = financialService.assessProofOfFunds(
                fixture.user().getId(), fixture.application().getId());

        assertThat(response.fundingGap()).isEqualTo(new BigDecimal("5000.00"));
        assertThat(response.visaFundingGap()).isEqualTo(new BigDecimal("0.00"));
        assertThat(response.meetsVisaMinimum()).isTrue();
        assertThat(response.passed()).isFalse();
        assertThat(response.summary()).startsWith("Fail.")
                .contains("GBP 5000.00 against your estimated cost");
    }

    @Test
    void assessProofOfFundsUsesThePlanOnlyWhenNoVisaRequirementIsOnFile() {
        Fixture fixture = fixture();
        stubOwnedApplication(fixture);
        FinancialPlan plan = savedPlan(fixture.application());
        plan.update("GBP", 1, new BigDecimal("24000.00"),
                null, null, null, null, null, null,
                new BigDecimal("30000.00"), null);
        when(financialPlanRepository.findByApplicationId(fixture.application().getId()))
                .thenReturn(Optional.of(plan));
        when(visaRequirementRepository.findFirstByCountryIgnoreCase("United Kingdom"))
                .thenReturn(Optional.empty());

        ProofOfFundsAssessmentResponse response = financialService.assessProofOfFunds(
                fixture.user().getId(), fixture.application().getId());

        assertThat(response.visaRequirementFound()).isFalse();
        assertThat(response.visaType()).isNull();
        assertThat(response.visaMinimumPerYear()).isNull();
        assertThat(response.visaMinimumTotal()).isNull();
        assertThat(response.visaFundingGap()).isNull();
        assertThat(response.meetsVisaMinimum()).isNull();
        assertThat(response.passed()).isTrue();
        assertThat(response.summary()).startsWith("Pass.")
                .contains("No visa requirement is on file");
    }

    @Test
    void assessProofOfFundsUsesThePrefilledDraftWhenNoPlanIsSaved() {
        Fixture fixture = fixture();
        stubOwnedApplication(fixture);
        when(financialPlanRepository.findByApplicationId(fixture.application().getId()))
                .thenReturn(Optional.empty());
        when(visaRequirementRepository.findFirstByCountryIgnoreCase("United Kingdom"))
                .thenReturn(Optional.empty());

        ProofOfFundsAssessmentResponse response = financialService.assessProofOfFunds(
                fixture.user().getId(), fixture.application().getId());

        assertThat(response.planSaved()).isFalse();
        assertThat(response.currency()).isEqualTo("GBP");
        assertThat(response.totalEstimatedCost()).isEqualTo(new BigDecimal("24000.00"));
        assertThat(response.fundingGap()).isEqualTo(new BigDecimal("24000.00"));
        assertThat(response.passed()).isFalse();
        assertThat(response.summary()).contains("GBP 24000.00 against your estimated cost");
    }

    @Test
    void assessProofOfFundsFailsWhenTheVisaRequirementUsesADifferentCurrency() {
        Fixture fixture = fixture();
        stubOwnedApplication(fixture);
        FinancialPlan plan = savedPlan(fixture.application());
        plan.update("GBP", 1, new BigDecimal("24000.00"),
                null, null, null, null, null, null,
                new BigDecimal("50000.00"), null);
        VisaRequirement requirement = new VisaRequirement("United Kingdom", "Student visa",
                new BigDecimal("10000.00"), "USD", Set.of(), 15, false, null);
        when(financialPlanRepository.findByApplicationId(fixture.application().getId()))
                .thenReturn(Optional.of(plan));
        when(visaRequirementRepository.findFirstByCountryIgnoreCase("United Kingdom"))
                .thenReturn(Optional.of(requirement));

        ProofOfFundsAssessmentResponse response = financialService.assessProofOfFunds(
                fixture.user().getId(), fixture.application().getId());

        assertThat(response.fundingGap()).isEqualTo(new BigDecimal("0.00"));
        assertThat(response.visaCurrency()).isEqualTo("USD");
        assertThat(response.visaMinimumTotal()).isEqualTo(new BigDecimal("10000.00"));
        assertThat(response.visaFundingGap()).isNull();
        assertThat(response.meetsVisaMinimum()).isFalse();
        assertThat(response.passed()).isFalse();
        assertThat(response.summary()).startsWith("Fail.")
                .contains("cannot be compared");
    }

    @Test
    void assessProofOfFundsRejectsAnApplicationTheCallerDoesNotOwn() {
        Fixture fixture = fixture();
        UUID applicationId = UUID.randomUUID();
        when(profileRepository.findByUserId(fixture.user().getId()))
                .thenReturn(Optional.of(fixture.profile()));
        when(applicationRepository.findByIdAndProfileId(applicationId, fixture.profile().getId()))
                .thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class,
                () -> financialService.assessProofOfFunds(fixture.user().getId(), applicationId));

        assertThat(exception.getMessage()).isEqualTo("Application not found");
        verifyNoInteractions(financialPlanRepository, visaRequirementRepository);
    }

    // ---- helpers ---------------------------------------------------------

    private record Fixture(User user, ApplicantProfile profile, University university,
                           Program program, Application application) {
    }

    private static Fixture fixture() {
        User user = new User("applicant@example.com", "hash", Role.APPLICANT);
        ReflectionTestUtils.setField(user, "id", UUID.randomUUID());
        ApplicantProfile profile = new ApplicantProfile(user, "Test Applicant");
        ReflectionTestUtils.setField(profile, "id", UUID.randomUUID());
        University university = new University("King's College London", "United Kingdom",
                "London", null, 10, null, true);
        ReflectionTestUtils.setField(university, "id", UUID.randomUUID());
        Program program = new Program(university, "MSc Computer Science", DegreeLevel.MASTER,
                "Computer Science", 12, new BigDecimal("24000.00"), "GBP", null, null,
                "Fall 2027", LocalDate.now().plusDays(200));
        ReflectionTestUtils.setField(program, "id", UUID.randomUUID());
        Application application = new Application(profile, university, program, "Fall 2027");
        ReflectionTestUtils.setField(application, "id", UUID.randomUUID());
        return new Fixture(user, profile, university, program, application);
    }

    private void stubOwnedApplication(Fixture fixture) {
        when(profileRepository.findByUserId(fixture.user().getId()))
                .thenReturn(Optional.of(fixture.profile()));
        when(applicationRepository.findByIdAndProfileId(
                fixture.application().getId(), fixture.profile().getId()))
                .thenReturn(Optional.of(fixture.application()));
    }

    private static FinancialPlan savedPlan(Application application) {
        FinancialPlan plan = new FinancialPlan(application);
        ReflectionTestUtils.setField(plan, "id", UUID.randomUUID());
        return plan;
    }

    private static VisaRequirement visaRequirement(String currency, String minFundsPerYear) {
        return new VisaRequirement("United Kingdom", "Student visa",
                new BigDecimal(minFundsPerYear), currency, Set.of(), 15, false, null);
    }

    private static SaveFinancialPlanRequest request(String currency, int years, String tuition) {
        return new SaveFinancialPlanRequest(currency, years, new BigDecimal(tuition),
                new BigDecimal("10000.00"), new BigDecimal("0.00"),
                new BigDecimal("0.00"), new BigDecimal("0.00"),
                new BigDecimal("0.00"), new BigDecimal("0.00"),
                new BigDecimal("5000.00"), new BigDecimal("0.00"));
    }
}
