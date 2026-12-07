package com.PassageAI.backend.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * An applicant's saved university. The pair is unique, so adding twice is a
 * no-op rather than a duplicate row.
 */
@Entity
@Table(name = "university_shortlist")
public class ShortlistedUniversity extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "profile_id", nullable = false)
    private ApplicantProfile profile;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "university_id", nullable = false)
    private University university;

    protected ShortlistedUniversity() {
        // Required by JPA.
    }

    public ShortlistedUniversity(ApplicantProfile profile, University university) {
        this.profile = profile;
        this.university = university;
    }

    public ApplicantProfile getProfile() {
        return profile;
    }

    public University getUniversity() {
        return university;
    }
}
