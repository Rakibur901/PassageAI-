package com.PassageAI.backend.service;

import com.PassageAI.backend.dto.PageResponse;
import com.PassageAI.backend.dto.UniversityProgramResponse;
import com.PassageAI.backend.dto.UniversityDetailResponse;
import com.PassageAI.backend.dto.UniversityFiltersResponse;
import com.PassageAI.backend.dto.UniversitySummaryResponse;
import com.PassageAI.backend.entity.ApplicantProfile;
import com.PassageAI.backend.entity.DegreeLevel;
import com.PassageAI.backend.entity.Program;
import com.PassageAI.backend.entity.University;
import com.PassageAI.backend.exception.ApiException;
import com.PassageAI.backend.exception.ResourceNotFoundException;
import com.PassageAI.backend.repository.ApplicantProfileRepository;
import com.PassageAI.backend.repository.ProgramRepository;
import com.PassageAI.backend.repository.UniversityRepository;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Applicant-facing university search and comparison (F3). */
@Service
public class UniversityService {

    public static final int MIN_COMPARE = 2;
    public static final int MAX_COMPARE = 4;

    private static final Pattern CURRENCY = Pattern.compile("[A-Z]{3}");

    private final UniversityRepository universityRepository;
    private final ProgramRepository programRepository;
    private final ApplicantProfileRepository applicantProfileRepository;

    public UniversityService(UniversityRepository universityRepository,
                             ProgramRepository programRepository,
                             ApplicantProfileRepository applicantProfileRepository) {
        this.universityRepository = universityRepository;
        this.programRepository = programRepository;
        this.applicantProfileRepository = applicantProfileRepository;
    }

    @Transactional(readOnly = true)
    public PageResponse<UniversitySummaryResponse> search(int page, int size, String q,
                                                          String country, String city,
                                                          String program,
                                                          DegreeLevel degreeLevel,
                                                          BigDecimal maxTuition,
                                                          String currency) {
        String filterCurrency = resolveCurrency(maxTuition, currency);

        Pageable pageable = PageRequest.of(page, size, Sort.by(
                Sort.Order.asc("ranking").nullsLast(),
                Sort.Order.asc("name")));

        Page<University> result = universityRepository.search(
                trimToNull(q),
                trimToNull(country),
                trimToNull(city),
                trimToNull(program),
                degreeLevel,
                maxTuition,
                filterCurrency,
                pageable);

        Map<UUID, ProgramStats> stats = loadStats(
                result.getContent().stream().map(University::getId).toList());

        return PageResponse.from(result.map(university -> summary(university, stats)));
    }

    @Transactional(readOnly = true)
    public UniversityDetailResponse detail(UUID universityId, UUID userId) {
        University university = findActive(universityId);
        Optional<ApplicantProfile> profile = userId == null
                ? Optional.empty()
                : applicantProfileRepository.findByUserId(userId);
        return detailOf(university, profile);
    }

    @Transactional(readOnly = true)
    public List<UniversityDetailResponse> compare(List<UUID> ids, UUID userId) {
        List<UUID> uniqueIds = ids == null ? List.of() : new ArrayList<>(new LinkedHashSet<>(ids));
        if (uniqueIds.size() < MIN_COMPARE || uniqueIds.size() > MAX_COMPARE) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Choose between 2 and 4 universities to compare");
        }

        Map<UUID, University> found = new HashMap<>();
        universityRepository.findAllById(uniqueIds)
                .forEach(university -> found.put(university.getId(), university));

        List<UUID> missing = uniqueIds.stream()
                .filter(id -> !found.containsKey(id) || !found.get(id).isActive())
                .toList();
        if (!missing.isEmpty()) {
            throw new ResourceNotFoundException("One or more universities were not found");
        }

        Optional<ApplicantProfile> profile = userId == null
                ? Optional.empty()
                : applicantProfileRepository.findByUserId(userId);
        return uniqueIds.stream()
                .map(id -> detailOf(found.get(id), profile))
                .toList();
    }

    @Transactional(readOnly = true)
    public UniversityFiltersResponse filters() {
        return new UniversityFiltersResponse(
                universityRepository.findDistinctCountries(),
                universityRepository.findDistinctCities(),
                universityRepository.findDistinctProgramFields());
    }

    /** Card summaries for an already-loaded list, used by the shortlist. */
    @Transactional(readOnly = true)
    public List<UniversitySummaryResponse> summaries(List<University> universities) {
        Map<UUID, ProgramStats> stats = loadStats(
                universities.stream().map(University::getId).toList());
        return universities.stream()
                .map(university -> summary(university, stats))
                .toList();
    }

    private UniversityDetailResponse detailOf(University university,
                                              Optional<ApplicantProfile> profile) {
        List<Program> programs =
                programRepository.findByUniversityIdOrderByTuitionPerYearAscNameAsc(
                        university.getId());
        List<UniversityProgramResponse> responses = programs.stream()
                .map(program -> toResponse(program, profile))
                .toList();
        return UniversityDetailResponse.from(university, responses);
    }

    private static UniversityProgramResponse toResponse(Program program,
                                              Optional<ApplicantProfile> profile) {
        EligibilityEvaluator.Result eligibility =
                EligibilityEvaluator.evaluate(program, profile);
        return UniversityProgramResponse.from(program, eligibility.eligible(), eligibility.gaps());
    }

    private University findActive(UUID universityId) {
        return universityRepository.findById(universityId)
                .filter(University::isActive)
                .orElseThrow(() -> new ResourceNotFoundException("University not found"));
    }

    private UniversitySummaryResponse summary(University university,
                                              Map<UUID, ProgramStats> stats) {
        ProgramStats programStats = stats.get(university.getId());
        return UniversitySummaryResponse.from(
                university,
                programStats == null ? 0 : programStats.count(),
                programStats == null ? null : programStats.minTuition(),
                programStats == null ? null : programStats.currency());
    }

    /**
     * Programme aggregates for the universities on one page. Programmes arrive
     * ordered by tuition, so the first row per university carries the min price
     * and its currency.
     */
    private Map<UUID, ProgramStats> loadStats(Collection<UUID> universityIds) {
        Map<UUID, ProgramStats> stats = new HashMap<>();
        if (universityIds.isEmpty()) {
            return stats;
        }

        List<Program> programs =
                programRepository.findByUniversityIdInOrderByUniversityIdAscTuitionPerYearAsc(
                        universityIds);
        for (Program program : programs) {
            UUID universityId = program.getUniversity().getId();
            ProgramStats current = stats.get(universityId);
            stats.put(universityId, current == null
                    ? new ProgramStats(1, program.getTuitionPerYear(), program.getCurrency())
                    : new ProgramStats(current.count() + 1, current.minTuition(),
                            current.currency()));
        }
        return stats;
    }

    /**
     * A tuition ceiling is only comparable inside one currency, so asking for a
     * limit without a currency is a client error rather than a hidden guess.
     */
    private static String resolveCurrency(BigDecimal maxTuition, String currency) {
        if (maxTuition == null) {
            return null;
        }
        if (maxTuition.signum() < 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Maximum tuition cannot be negative");
        }
        String normalised = trimToNull(currency);
        if (normalised == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Currency is required when maximum tuition is set");
        }
        normalised = normalised.toUpperCase(Locale.ROOT);
        if (!CURRENCY.matcher(normalised).matches()) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Currency must be a three-letter code such as USD or GBP");
        }
        return normalised;
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private record ProgramStats(long count, BigDecimal minTuition, String currency) {
    }
}
