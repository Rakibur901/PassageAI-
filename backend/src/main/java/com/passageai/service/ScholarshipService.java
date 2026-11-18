package com.passageai.service;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.passageai.dto.PagedResponse;
import com.passageai.dto.ScholarshipResponse;
import com.passageai.exception.NotFoundException;
import com.passageai.model.Country;
import com.passageai.model.Scholarship;
import com.passageai.model.SavedScholarship;
import com.passageai.repository.CountryRepository;
import com.passageai.repository.SavedScholarshipRepository;
import com.passageai.repository.ScholarshipRepository;

/**
 * F6 – Scholarship discovery, shortlist and compare.
 *
 * <p>MVC role: Service — holds all business rules so that the controller
 * stays thin and the view never touches persistence directly.</p>
 */
@Service
@Transactional(readOnly = true)
public class ScholarshipService {

    private static final int MAX_COMPARE = 4;

    private final ScholarshipRepository   scholarshipRepo;
    private final CountryRepository       countryRepo;
    private final SavedScholarshipRepository savedRepo;

    public ScholarshipService(
            ScholarshipRepository scholarshipRepo,
            CountryRepository countryRepo,
            SavedScholarshipRepository savedRepo) {
        this.scholarshipRepo = scholarshipRepo;
        this.countryRepo     = countryRepo;
        this.savedRepo       = savedRepo;
    }

    // ----------------------------------------------------------------
    // List with filter + pagination
    // ----------------------------------------------------------------

    /**
     * Returns a paginated list of approved scholarships matching the given filters.
     *
     * @param countryCode 2-letter ISO code, or null for any country
     * @param level       academic level enum value, or null
     * @param fundingType funding type enum value, or null
     * @param search      partial name/provider text, or null
     * @param page        0-based page number
     * @param size        page size (capped at 50)
     * @param userId      authenticated user UUID for saved-state enrichment, or null
     */
    public PagedResponse<ScholarshipResponse> list(
            String countryCode, String level, String fundingType,
            String search, int page, int size, UUID userId) {

        int safePage = Math.max(0, page);
        int safeSize = Math.min(50, Math.max(1, size));

        // Resolve optional country filter to a UUID
        UUID countryId = null;
        if (countryCode != null && !countryCode.isBlank()) {
            countryId = countryRepo.findByCountryCode(countryCode.toUpperCase())
                    .map(Country::getId)
                    .orElse(null); // unknown code → no results (filter remains)
        }

        String safeSearch = (search != null && !search.isBlank()) ? search.strip() : null;
        String safeLevel  = (level  != null && !level.isBlank())  ? level.strip()  : null;
        String safeFunding = (fundingType != null && !fundingType.isBlank()) ? fundingType.strip() : null;

        Pageable pageable = PageRequest.of(safePage, safeSize);
        Page<Scholarship> pageResult = scholarshipRepo.findApproved(
                countryId, safeLevel, safeFunding, safeSearch, pageable);

        // Build country lookup map to avoid N+1 queries
        Set<UUID> countryIds = pageResult.getContent().stream()
                .map(Scholarship::getCountryId)
                .collect(Collectors.toSet());
        Map<UUID, Country> countries = countryRepo.findAllById(countryIds).stream()
                .collect(Collectors.toMap(Country::getId, Function.identity()));

        // Collect saved IDs for the authenticated user
        Set<UUID> savedIds = userId != null
                ? Set.copyOf(savedRepo.findScholarshipIdsByUserId(userId))
                : Set.of();

        List<ScholarshipResponse> items = pageResult.getContent().stream()
                .map(s -> toResponse(s, countries.get(s.getCountryId()), savedIds.contains(s.getId())))
                .toList();

        return PagedResponse.of(items, safePage, safeSize, pageResult.getTotalElements());
    }

    // ----------------------------------------------------------------
    // Single scholarship detail
    // ----------------------------------------------------------------

    public ScholarshipResponse getById(UUID id, UUID userId) {
        Scholarship s = scholarshipRepo.findById(id)
                .filter(sc -> "APPROVED".equals(sc.getPublicationStatus()))
                .orElseThrow(() -> NotFoundException.scholarship(id));

        Country country = countryRepo.findById(s.getCountryId())
                .orElseThrow(() -> NotFoundException.country(s.getCountryId()));

        boolean saved = userId != null
                && savedRepo.existsByUserIdAndScholarshipId(userId, id);

        return toResponse(s, country, saved);
    }

    // ----------------------------------------------------------------
    // Compare up to MAX_COMPARE scholarships side-by-side
    // ----------------------------------------------------------------

    public List<ScholarshipResponse> compare(List<UUID> ids, UUID userId) {
        if (ids == null || ids.isEmpty()) {
            throw new IllegalArgumentException("Provide at least one scholarship ID to compare.");
        }
        if (ids.size() > MAX_COMPARE) {
            throw new IllegalArgumentException(
                    "Cannot compare more than " + MAX_COMPARE + " scholarships at once.");
        }

        List<Scholarship> scholarships = scholarshipRepo.findApprovedByIds(ids);

        Set<UUID> countryIds = scholarships.stream()
                .map(Scholarship::getCountryId)
                .collect(Collectors.toSet());
        Map<UUID, Country> countries = countryRepo.findAllById(countryIds).stream()
                .collect(Collectors.toMap(Country::getId, Function.identity()));

        Set<UUID> savedIds = userId != null
                ? Set.copyOf(savedRepo.findScholarshipIdsByUserId(userId))
                : Set.of();

        return scholarships.stream()
                .map(s -> toResponse(s, countries.get(s.getCountryId()), savedIds.contains(s.getId())))
                .toList();
    }

    // ----------------------------------------------------------------
    // Save / unsave (requires authenticated userId)
    // ----------------------------------------------------------------

    @Transactional
    public void save(UUID userId, UUID scholarshipId) {
        // Verify the scholarship exists and is approved
        scholarshipRepo.findById(scholarshipId)
                .filter(s -> "APPROVED".equals(s.getPublicationStatus()))
                .orElseThrow(() -> NotFoundException.scholarship(scholarshipId));

        if (!savedRepo.existsByUserIdAndScholarshipId(userId, scholarshipId)) {
            SavedScholarship saved = new SavedScholarship();
            saved.setUserId(userId);
            saved.setScholarshipId(scholarshipId);
            savedRepo.save(saved);
        }
    }

    @Transactional
    public void unsave(UUID userId, UUID scholarshipId) {
        if (!savedRepo.existsByUserIdAndScholarshipId(userId, scholarshipId)) {
            throw new NotFoundException("Scholarship " + scholarshipId + " is not in your saved list.");
        }
        savedRepo.deleteByUserIdAndScholarshipId(userId, scholarshipId);
    }

    /** Return all scholarships saved by this user. */
    public List<ScholarshipResponse> listSaved(UUID userId) {
        List<UUID> savedIds = savedRepo.findScholarshipIdsByUserId(userId);
        if (savedIds.isEmpty()) return List.of();

        List<Scholarship> scholarships = scholarshipRepo.findApprovedByIds(savedIds);

        Set<UUID> countryIds = scholarships.stream()
                .map(Scholarship::getCountryId)
                .collect(Collectors.toSet());
        Map<UUID, Country> countries = countryRepo.findAllById(countryIds).stream()
                .collect(Collectors.toMap(Country::getId, Function.identity()));

        return scholarships.stream()
                .map(s -> toResponse(s, countries.get(s.getCountryId()), true))
                .toList();
    }

    // ----------------------------------------------------------------
    // Mapping helper (Model → DTO)
    // ----------------------------------------------------------------

    private ScholarshipResponse toResponse(Scholarship s, Country country, boolean saved) {
        return new ScholarshipResponse(
                s.getId(),
                s.getCountryId(),
                country != null ? country.getCountryCode() : null,
                country != null ? country.getName()        : null,
                s.getName(),
                s.getProvider(),
                s.getAcademicLevel(),
                s.getFieldOfStudy(),
                s.getFundingType(),
                s.getAmount(),
                s.getCurrencyCode(),
                s.getDeadline(),
                s.getEligibilityText(),
                s.getOfficialUrl(),
                s.isAllNationalitiesEligible(),
                saved,
                s.getCreatedAt(),
                s.getUpdatedAt()
        );
    }
}
