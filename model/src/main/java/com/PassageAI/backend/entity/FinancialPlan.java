package com.PassageAI.backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Relocation cost estimate for one application (F12). A plan is created and
 * replaced through the application resource; output totals and gaps are always
 * derived here so the UI and future F13 assessment share one rule.
 */
@Entity
@Table(name = "financial_plans")
public class FinancialPlan extends BaseEntity {

    private static final int MONEY_SCALE = 2;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "application_id", nullable = false, unique = true)
    private Application application;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(name = "duration_years", nullable = false)
    private int durationYears;

    @Column(name = "tuition_per_year", nullable = false, precision = 14, scale = 2)
    private BigDecimal tuitionPerYear;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal accommodation;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal transportation;

    @Column(name = "living_cost", nullable = false, precision = 14, scale = 2)
    private BigDecimal livingCost;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal insurance;

    @Column(name = "visa_fees", nullable = false, precision = 14, scale = 2)
    private BigDecimal visaFees;

    @Column(name = "other_costs", nullable = false, precision = 14, scale = 2)
    private BigDecimal otherCosts;

    @Column(name = "available_funds", nullable = false, precision = 14, scale = 2)
    private BigDecimal availableFunds;

    @Column(name = "scholarship_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal scholarshipAmount;

    protected FinancialPlan() {
        // Required by JPA.
    }

    /**
     * Draft defaults for an application that has no saved plan yet. Tuition,
     * currency and duration come from the target program (F3); other lines start
     * at zero for the applicant to fill in.
     */
    public FinancialPlan(Application application) {
        this.application = application;
        this.currency = application.getProgram().getCurrency();
        this.durationYears = yearsFor(application.getProgram().getDurationMonths());
        this.tuitionPerYear = money(application.getProgram().getTuitionPerYear());
        this.accommodation = zero();
        this.transportation = zero();
        this.livingCost = zero();
        this.insurance = zero();
        this.visaFees = zero();
        this.otherCosts = zero();
        this.availableFunds = zero();
        this.scholarshipAmount = zero();
    }

    /** Replaces every editable field; the PUT endpoint is a full replace. */
    public void update(String currency, int durationYears, BigDecimal tuitionPerYear,
                       BigDecimal accommodation, BigDecimal transportation,
                       BigDecimal livingCost, BigDecimal insurance, BigDecimal visaFees,
                       BigDecimal otherCosts, BigDecimal availableFunds,
                       BigDecimal scholarshipAmount) {
        this.currency = currency;
        this.durationYears = durationYears;
        this.tuitionPerYear = money(tuitionPerYear);
        this.accommodation = money(accommodation);
        this.transportation = money(transportation);
        this.livingCost = money(livingCost);
        this.insurance = money(insurance);
        this.visaFees = money(visaFees);
        this.otherCosts = money(otherCosts);
        this.availableFunds = money(availableFunds);
        this.scholarshipAmount = money(scholarshipAmount);
    }

    /**
     * Tuition is per year and multiplied by the planned duration; the remaining
     * lines are already whole-plan estimates.
     */
    public BigDecimal calculateTotal() {
        return tuitionPerYear.multiply(BigDecimal.valueOf(durationYears))
                .add(accommodation)
                .add(transportation)
                .add(livingCost)
                .add(insurance)
                .add(visaFees)
                .add(otherCosts)
                .setScale(MONEY_SCALE, RoundingMode.HALF_UP);
    }

    /** What is still unfunded after available funds and scholarships (never negative). */
    public BigDecimal calculateFundingGap() {
        BigDecimal gap = calculateTotal()
                .subtract(availableFunds)
                .subtract(scholarshipAmount);
        return gap.max(zero()).setScale(MONEY_SCALE, RoundingMode.HALF_UP);
    }

    /**
     * Whether the applicant's available funds plus scholarships cover the visa
     * requirement's minimum funds for the planned duration. Amounts in
     * different currencies are never compared silently.
     */
    public boolean meetsProofOfFunds(VisaRequirement requirement) {
        if (requirement == null || requirement.getMinFundsPerYear() == null) {
            return false;
        }
        String requiredCurrency = requirement.getCurrency();
        if (requiredCurrency != null && !requiredCurrency.equalsIgnoreCase(currency)) {
            return false;
        }
        BigDecimal required = requirement.getMinFundsPerYear()
                .multiply(BigDecimal.valueOf(durationYears))
                .setScale(MONEY_SCALE, RoundingMode.HALF_UP);
        BigDecimal funded = availableFunds.add(scholarshipAmount);
        return funded.compareTo(required) >= 0;
    }

    public Application getApplication() {
        return application;
    }

    public String getCurrency() {
        return currency;
    }

    public int getDurationYears() {
        return durationYears;
    }

    public BigDecimal getTuitionPerYear() {
        return tuitionPerYear;
    }

    public BigDecimal getAccommodation() {
        return accommodation;
    }

    public BigDecimal getTransportation() {
        return transportation;
    }

    public BigDecimal getLivingCost() {
        return livingCost;
    }

    public BigDecimal getInsurance() {
        return insurance;
    }

    public BigDecimal getVisaFees() {
        return visaFees;
    }

    public BigDecimal getOtherCosts() {
        return otherCosts;
    }

    public BigDecimal getAvailableFunds() {
        return availableFunds;
    }

    public BigDecimal getScholarshipAmount() {
        return scholarshipAmount;
    }

    private static int yearsFor(int durationMonths) {
        return Math.max(1, (int) Math.ceil(durationMonths / 12.0));
    }

    private static BigDecimal money(BigDecimal value) {
        return (value == null ? BigDecimal.ZERO : value)
                .setScale(MONEY_SCALE, RoundingMode.HALF_UP);
    }

    private static BigDecimal zero() {
        return BigDecimal.ZERO.setScale(MONEY_SCALE, RoundingMode.HALF_UP);
    }
}
