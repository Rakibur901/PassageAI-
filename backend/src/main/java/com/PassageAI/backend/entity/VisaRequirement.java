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
import java.util.LinkedHashSet;
import org.hibernate.annotations.BatchSize;
import java.util.Set;

@Entity
@Table(name = "visa_requirements")
public class VisaRequirement extends BaseEntity {

    @Column(nullable = false, length = 80)
    private String country;

    @Column(name = "visa_type", nullable = false, length = 120)
    private String visaType;

    @Column(name = "min_funds_per_year", precision = 12, scale = 2)
    private BigDecimal minFundsPerYear;

    @Column(length = 3)
    private String currency;

    @ElementCollection
    @CollectionTable(name = "visa_requirement_documents",
            joinColumns = @JoinColumn(name = "visa_requirement_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "document_type", nullable = false, length = 40)
    @BatchSize(size = 50)
    private Set<DocumentType> requiredDocuments = new LinkedHashSet<>();

    @Column(name = "processing_time_days")
    private Integer processingTimeDays;

    @Column(name = "interview_required", nullable = false)
    private boolean interviewRequired;

    @Column(columnDefinition = "TEXT")
    private String notes;

    protected VisaRequirement() {
        // Required by JPA.
    }

    public VisaRequirement(String country, String visaType, BigDecimal minFundsPerYear,
                           String currency, Set<DocumentType> requiredDocuments,
                           Integer processingTimeDays, boolean interviewRequired, String notes) {
        updateDetails(country, visaType, minFundsPerYear, currency, requiredDocuments,
                processingTimeDays, interviewRequired, notes);
    }

    public void updateDetails(String country, String visaType, BigDecimal minFundsPerYear,
                              String currency, Set<DocumentType> requiredDocuments,
                              Integer processingTimeDays, boolean interviewRequired,
                              String notes) {
        this.country = country;
        this.visaType = visaType;
        this.minFundsPerYear = minFundsPerYear;
        this.currency = currency;
        this.requiredDocuments.clear();
        if (requiredDocuments != null) {
            this.requiredDocuments.addAll(requiredDocuments);
        }
        this.processingTimeDays = processingTimeDays;
        this.interviewRequired = interviewRequired;
        this.notes = notes;
    }

    public String getCountry() {
        return country;
    }

    public String getVisaType() {
        return visaType;
    }

    public BigDecimal getMinFundsPerYear() {
        return minFundsPerYear;
    }

    public String getCurrency() {
        return currency;
    }

    public Set<DocumentType> getRequiredDocuments() {
        return requiredDocuments;
    }

    public Integer getProcessingTimeDays() {
        return processingTimeDays;
    }

    public boolean isInterviewRequired() {
        return interviewRequired;
    }

    public String getNotes() {
        return notes;
    }
}
