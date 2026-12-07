package com.PassageAI.backend.service;

import com.PassageAI.backend.dto.UniversitySummaryResponse;
import com.PassageAI.backend.entity.ApplicantProfile;
import com.PassageAI.backend.entity.ShortlistedUniversity;
import com.PassageAI.backend.entity.University;
import com.PassageAI.backend.exception.ResourceNotFoundException;
import com.PassageAI.backend.repository.ApplicantProfileRepository;
import com.PassageAI.backend.repository.ShortlistedUniversityRepository;
import com.PassageAI.backend.repository.UniversityRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The applicant's private university shortlist (F3). Every operation resolves
 * the profile from the authenticated user; no caller can pass someone else's
 * profile id.
 */
@Service
public class ShortlistService {

    private final ShortlistedUniversityRepository shortlistRepository;
    private final ApplicantProfileRepository applicantProfileRepository;
    private final UniversityRepository universityRepository;
    private final UniversityService universityService;

    public ShortlistService(ShortlistedUniversityRepository shortlistRepository,
                            ApplicantProfileRepository applicantProfileRepository,
                            UniversityRepository universityRepository,
                            UniversityService universityService) {
        this.shortlistRepository = shortlistRepository;
        this.applicantProfileRepository = applicantProfileRepository;
        this.universityRepository = universityRepository;
        this.universityService = universityService;
    }

    /** Returns an empty list rather than 404 when the profile is not created yet. */
    @Transactional(readOnly = true)
    public List<UniversitySummaryResponse> list(UUID userId) {
        Optional<ApplicantProfile> profile = applicantProfileRepository.findByUserId(userId);
        if (profile.isEmpty()) {
            return List.of();
        }
        List<University> universities =
                shortlistRepository.findByProfileIdOrderByCreatedAtDesc(profile.get().getId())
                        .stream()
                        .map(ShortlistedUniversity::getUniversity)
                        .toList();
        return universityService.summaries(universities);
    }

    /** Idempotent: adding an already shortlisted university succeeds silently. */
    @Transactional
    public void add(UUID userId, UUID universityId) {
        ApplicantProfile profile = requireProfile(userId);
        if (!universityRepository.existsByIdAndActiveTrue(universityId)) {
            throw new ResourceNotFoundException("University not found");
        }
        shortlistRepository.insertIfMissing(UUID.randomUUID(), profile.getId(), universityId);
    }

    /** Idempotent: removing something that is not shortlisted succeeds silently. */
    @Transactional
    public void remove(UUID userId, UUID universityId) {
        ApplicantProfile profile = requireProfile(userId);
        if (!universityRepository.existsById(universityId)) {
            throw new ResourceNotFoundException("University not found");
        }
        shortlistRepository.findByProfileIdAndUniversityId(profile.getId(), universityId)
                .ifPresent(shortlistRepository::delete);
    }

    private ApplicantProfile requireProfile(UUID userId) {
        return applicantProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Create your profile before shortlisting universities"));
    }
}
