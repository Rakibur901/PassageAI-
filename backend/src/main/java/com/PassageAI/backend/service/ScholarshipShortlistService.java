package com.PassageAI.backend.service;

import com.PassageAI.backend.dto.ScholarshipSummaryResponse;
import com.PassageAI.backend.entity.ApplicantProfile;
import com.PassageAI.backend.entity.Scholarship;
import com.PassageAI.backend.entity.ShortlistedScholarship;
import com.PassageAI.backend.exception.ResourceNotFoundException;
import com.PassageAI.backend.repository.ApplicantProfileRepository;
import com.PassageAI.backend.repository.ScholarshipRepository;
import com.PassageAI.backend.repository.ShortlistedScholarshipRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The applicant's private scholarship shortlist (F6). Every operation resolves
 * the profile from the authenticated user; no caller can pass someone else's
 * profile id.
 */
@Service
public class ScholarshipShortlistService {

    private final ShortlistedScholarshipRepository shortlistRepository;
    private final ApplicantProfileRepository applicantProfileRepository;
    private final ScholarshipRepository scholarshipRepository;
    private final ScholarshipService scholarshipService;

    public ScholarshipShortlistService(
            ShortlistedScholarshipRepository shortlistRepository,
            ApplicantProfileRepository applicantProfileRepository,
            ScholarshipRepository scholarshipRepository,
            ScholarshipService scholarshipService) {
        this.shortlistRepository = shortlistRepository;
        this.applicantProfileRepository = applicantProfileRepository;
        this.scholarshipRepository = scholarshipRepository;
        this.scholarshipService = scholarshipService;
    }

    /** Returns an empty list rather than 404 when the profile is not created yet. */
    @Transactional(readOnly = true)
    public List<ScholarshipSummaryResponse> list(UUID userId) {
        Optional<ApplicantProfile> profile = applicantProfileRepository.findByUserId(userId);
        if (profile.isEmpty()) {
            return List.of();
        }
        List<Scholarship> scholarships =
                shortlistRepository.findByProfileIdOrderByCreatedAtDesc(profile.get().getId())
                        .stream()
                        .map(ShortlistedScholarship::getScholarship)
                        .toList();
        return scholarshipService.summaries(scholarships);
    }

    /** Idempotent: adding an already shortlisted scholarship succeeds silently. */
    @Transactional
    public void add(UUID userId, UUID scholarshipId) {
        ApplicantProfile profile = requireProfile(userId);
        if (!scholarshipRepository.existsById(scholarshipId)) {
            throw new ResourceNotFoundException("Scholarship not found");
        }
        shortlistRepository.insertIfMissing(UUID.randomUUID(), profile.getId(), scholarshipId);
    }

    /** Idempotent: removing something that is not shortlisted succeeds silently. */
    @Transactional
    public void remove(UUID userId, UUID scholarshipId) {
        ApplicantProfile profile = requireProfile(userId);
        if (!scholarshipRepository.existsById(scholarshipId)) {
            throw new ResourceNotFoundException("Scholarship not found");
        }
        shortlistRepository.findByProfileIdAndScholarshipId(profile.getId(), scholarshipId)
                .ifPresent(shortlistRepository::delete);
    }

    private ApplicantProfile requireProfile(UUID userId) {
        return applicantProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Create your profile before shortlisting scholarships"));
    }
}
