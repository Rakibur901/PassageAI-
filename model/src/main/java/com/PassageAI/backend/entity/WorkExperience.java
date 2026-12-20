package com.PassageAI.backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDate;

@Entity
@Table(name = "work_experiences")
public class WorkExperience extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "profile_id", nullable = false)
    private ApplicantProfile profile;

    @Column(nullable = false, length = 160)
    private String employer;

    @Column(name = "job_title", nullable = false, length = 120)
    private String jobTitle;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date")
    private LocalDate endDate;

    @Column(nullable = false)
    private boolean current;

    @Column(columnDefinition = "TEXT")
    private String description;

    protected WorkExperience() {
        // Required by JPA.
    }

    public WorkExperience(String employer, String jobTitle, LocalDate startDate,
                          LocalDate endDate, boolean current, String description) {
        update(employer, jobTitle, startDate, endDate, current, description);
    }

    public void update(String employer, String jobTitle, LocalDate startDate,
                       LocalDate endDate, boolean current, String description) {
        this.employer = employer;
        this.jobTitle = jobTitle;
        this.startDate = startDate;
        this.endDate = current ? null : endDate;
        this.current = current;
        this.description = description;
    }

    void attachTo(ApplicantProfile profile) {
        this.profile = profile;
    }

    public ApplicantProfile getProfile() {
        return profile;
    }

    public String getEmployer() {
        return employer;
    }

    public String getJobTitle() {
        return jobTitle;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public boolean isCurrent() {
        return current;
    }

    public String getDescription() {
        return description;
    }
}
