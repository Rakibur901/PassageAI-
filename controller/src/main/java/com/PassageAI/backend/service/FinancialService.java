package com.PassageAI.backend.service;

import com.PassageAI.backend.dto.FinancialPlanResponse;
import com.PassageAI.backend.dto.ProofOfFundsAssessmentResponse;
import com.PassageAI.backend.dto.SaveFinancialPlanRequest;
import com.PassageAI.backend.entity.ApplicantProfile;
import com.PassageAI.backend.entity.Application;
import com.PassageAI.backend.entity.FinancialPlan;
import com.PassageAI.backend.entity.VisaRequirement;
import com.PassageAI.backend.exception.ResourceNotFoundException;
import com.PassageAI.backend.repository.ApplicantProfileRepository;
import com.PassageAI.backend.repository.ApplicationRepository;
import com.PassageAI.backend.repository.FinancialPlanRepository;
import com.PassageAI.backend.repository.VisaRequirementRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Relocation cost plans and proof of funds assessments for the caller's
 * applications (F12, F13). Ownership is always resolved through the caller's
 * profile; totals, gaps and verdicts are calculated by the backend, never
 * accepted from the request.
 */
@Service
public class FinancialService {

    private static final int MONEY_SCALE = 2;
    private static final BigDecimal ZERO = BigDecimal.ZERO.setScale(MONEY_SCALE, RoundingMode.HALF_UP);

    private final FinancialPlanRepository financialPlanRepository;
    private final ApplicationRepository applicationRepository;
    private final ApplicantProfileRepository profileRepository;
    private final VisaRequirementRepository visaRequirementRepository;

    public FinancialService(FinancialPlanRepository financialPlanRepository,
                            ApplicationRepository applicationRepository,
                            ApplicantProfileRepository profileRepository,
                            VisaRequirementRepository visaRequirementRepository) {
        this.financialPlanRepository = financialPlanRepository;
        this.applicationRepository = applicationRepository;
        this.profileRepository = profileRepository;
        this.visaRequirementRepository = visaRequirementRepository;
    }

    /**
     * Returns the stored plan, or a non-persisted draft prefilled from the
     * application's program when the applicant has not saved one yet.
     */
    @Transactional(readOnly = true)
    public FinancialPlanResponse getPlan(UUID userId, UUID applicationId) {
        Application application = requireOwnedApplication(userId, applicationId);
        FinancialPlan plan = financialPlanRepository.findByApplicationId(applicationId)
                .orElseGet(() -> new FinancialPlan(application));
        return FinancialPlanResponse.from(plan);
    }

    /** Creates the plan on first save, then replaces it on later saves. */
    @Transactional
    public FinancialPlanResponse savePlan(UUID userId, UUID applicationId,
                                          SaveFinancialPlanRequest request) {
        Application application = requireOwnedApplication(userId, applicationId);
        FinancialPlan plan = financialPlanRepository.findByApplicationId(applicationId)
                .orElseGet(() -> new FinancialPlan(application));
        plan.update(
                request.currency(),
                request.durationYears(),
                request.tuitionPerYear(),
                request.accommodation(),
                request.transportation(),
                request.livingCost(),
                request.insurance(),
                request.visaFees(),
                request.otherCosts(),
                request.availableFunds(),
                request.scholarshipAmount());
        return FinancialPlanResponse.from(financialPlanRepository.save(plan));
    }

    /**
     * Assesses proof of funds for one application (F13). Checks the plan total,
     * and also the destination visa requirement's minimum funds when a
     * comparable minimum is on file. With no requirement or no minimum on file
     * the plan total is the only threshold; mismatched currencies always fail
     * rather than being compared silently.
     */
    @Transactional(readOnly = true)
    public ProofOfFundsAssessmentResponse assessProofOfFunds(UUID userId, UUID applicationId) {
        Application application = requireOwnedApplication(userId, applicationId);
        Optional<FinancialPlan> storedPlan = financialPlanRepository.findByApplicationId(applicationId);
        FinancialPlan plan = storedPlan.orElseGet(() -> new FinancialPlan(application));

        BigDecimal totalEstimatedCost = plan.calculateTotal();
        BigDecimal totalFunding = plan.getAvailableFunds()
                .add(plan.getScholarshipAmount())
                .setScale(MONEY_SCALE, RoundingMode.HALF_UP);
        BigDecimal fundingGap = plan.calculateFundingGap();

        String country = application.getUniversity().getCountry();
        Optional<VisaRequirement> requirement = country == null || country.isBlank()
                ? Optional.empty()
                : visaRequirementRepository.findFirstByCountryIgnoreCase(country);

        boolean visaRequirementFound = requirement.isPresent();
        String visaType = requirement.map(VisaRequirement::getVisaType).orElse(null);
        String visaCurrency = requirement.map(VisaRequirement::getCurrency).orElse(null);
        BigDecimal visaMinimumPerYear = requirement
                .map(VisaRequirement::getMinFundsPerYear)
                .orElse(null);

        BigDecimal visaMinimumTotal = null;
        BigDecimal visaFundingGap = null;
        Boolean meetsVisaMinimum = null;
        boolean currencyComparable = true;

        if (requirement.isPresent() && visaMinimumPerYear != null) {
            visaMinimumTotal = visaMinimumPerYear
                    .multiply(BigDecimal.valueOf(plan.getDurationYears()))
                    .setScale(MONEY_SCALE, RoundingMode.HALF_UP);
            currencyComparable = visaCurrency == null || visaCurrency.equalsIgnoreCase(plan.getCurrency());
            if (currencyComparable) {
                meetsVisaMinimum = plan.meetsProofOfFunds(requirement.get());
                visaFundingGap = visaMinimumTotal.subtract(totalFunding)
                        .max(ZERO)
                        .setScale(MONEY_SCALE, RoundingMode.HALF_UP);
            } else {
                meetsVisaMinimum = false;
            }
        }

        boolean planCovered = fundingGap.compareTo(ZERO) == 0;
        boolean visaCheckApplies = visaRequirementFound && visaMinimumPerYear != null;
        boolean passed;
        if (!visaCheckApplies) {
            passed = planCovered;
        } else if (!currencyComparable) {
            passed = false;
        } else {
            passed = planCovered && Boolean.TRUE.equals(meetsVisaMinimum);
        }

        String summary = buildAssessmentSummary(
                passed,
                planCovered,
                fundingGap,
                plan.getCurrency(),
                country,
                visaRequirementFound,
                visaType,
                visaMinimumPerYear,
                currencyComparable,
                visaCurrency,
                visaFundingGap);

        return new ProofOfFundsAssessmentResponse(
                application.getId(),
                application.getUniversity().getName(),
                application.getProgram().getName(),
                country,
                plan.getCurrency(),
                plan.getDurationYears(),
                storedPlan.isPresent(),
                totalEstimatedCost,
                plan.getAvailableFunds(),
                plan.getScholarshipAmount(),
                totalFunding,
                fundingGap,
                visaRequirementFound,
                visaType,
                visaCurrency,
                visaMinimumPerYear,
                visaMinimumTotal,
                visaFundingGap,
                meetsVisaMinimum,
                passed,
                summary);
    }

    private static String buildAssessmentSummary(boolean passed,
                                                 boolean planCovered,
                                                 BigDecimal fundingGap,
                                                 String currency,
                                                 String country,
                                                 boolean visaRequirementFound,
                                                 String visaType,
                                                 BigDecimal visaMinimumPerYear,
                                                 boolean currencyComparable,
                                                 String visaCurrency,
                                                 BigDecimal visaFundingGap) {
        if (visaRequirementFound && visaMinimumPerYear != null && !currencyComparable) {
            return "Fail. The visa requirement minimum is in %s, but this plan is in %s; the amounts cannot be compared."
                    .formatted(visaCurrency == null ? "another currency" : visaCurrency, currency);
        }

        if (passed) {
            if (visaRequirementFound && visaMinimumPerYear != null) {
                return "Pass. Your available funds and scholarships cover both the estimated cost and the visa minimum.";
            }
            if (visaRequirementFound) {
                return "Pass. No minimum funds amount is on file for the %s requirement, so your funds were checked against the estimated cost only."
                        .formatted(visaType);
            }
            return "Pass. No visa requirement is on file for %s, so your funds were checked against the estimated cost only."
                    .formatted(country == null || country.isBlank() ? "this destination" : country);
        }

        StringBuilder summary = new StringBuilder("Fail.");
        if (!planCovered) {
            summary.append(" You are short ").append(money(currency, fundingGap))
                    .append(" against your estimated cost.");
        }
        if (visaRequirementFound && visaMinimumPerYear != null
                && visaFundingGap != null && visaFundingGap.compareTo(ZERO) > 0) {
            summary.append(" You are short ").append(money(visaCurrency == null ? currency : visaCurrency, visaFundingGap))
                    .append(" against the visa minimum.");
        }
        if (visaRequirementFound && visaMinimumPerYear == null) {
            summary.append(" No minimum funds amount is on file for the ")
                    .append(visaType).append(" requirement.");
        }
        if (!visaRequirementFound) {
            summary.append(" No visa requirement is on file for ")
                    .append(country == null || country.isBlank() ? "this destination" : country)
                    .append(".");
        }
        return summary.toString();
    }

    private static String money(String currency, BigDecimal amount) {
        return currency + " " + amount.setScale(MONEY_SCALE, RoundingMode.HALF_UP).toPlainString();
    }

    private Application requireOwnedApplication(UUID userId, UUID applicationId) {
        ApplicantProfile profile = profileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found"));
        return applicationRepository.findByIdAndProfileId(applicationId, profile.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Application not found"));
    }
}
