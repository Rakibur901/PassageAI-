package com.PassageAI.backend.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * An applicant's saved scholarship. The pair is unique, so adding twice is a
 * no-op rather than a duplicate row.
 */
@Entity
@Table(name = "scholarship_shortlist")
public class ShortlistedScholarship extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "profile_id", nullable = false)
    private ApplicantProfile profile;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "scholarship_id", nullable = false)
    private Scholarship scholarship;

    protected ShortlistedScholarship() {
        // Required by JPA.
    }

    public ShortlistedScholarship(ApplicantProfile profile, Scholarship scholarship) {
        this.profile = profile;
        this.scholarship = scholarship;
    }

    public ApplicantProfile getProfile() {
        return profile;
    }

    public Scholarship getScholarship() {
        return scholarship;
    }
}
