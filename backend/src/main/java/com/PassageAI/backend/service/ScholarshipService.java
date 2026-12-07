package com.PassageAI.backend.service;

import com.PassageAI.backend.dto.PageResponse;
import com.PassageAI.backend.dto.ScholarshipFiltersResponse;
import com.PassageAI.backend.dto.ScholarshipSummaryResponse;
import com.PassageAI.backend.entity.DegreeLevel;
import com.PassageAI.backend.entity.FundingType;
import com.PassageAI.backend.entity.Scholarship;
import com.PassageAI.backend.exception.ApiException;
import com.PassageAI.backend.exception.ResourceNotFoundException;
import com.PassageAI.backend.repository.ScholarshipRepository;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Applicant-facing scholarship search, comparison and deadline flags (F6). */
@Service
public class ScholarshipService {

    public static final int MIN_COMPARE = 2;
    public static final int MAX_COMPARE = 4;

    /**
     * A deadline within this many days is highlighted in the UI as closing soon.
     * Two months keeps the warning useful without flagging half the catalog.
     */
    public static final int CLOSING_SOON_DAYS = 60;

    /** A far-future sentinel avoids passing an untyped null date to PostgreSQL. */
    public static final LocalDate NO_DEADLINE_LIMIT = LocalDate.of(9999, 12, 31);

    private final ScholarshipRepository scholarshipRepository;

    public ScholarshipService(ScholarshipRepository scholarshipRepository) {
        this.scholarshipRepository = scholarshipRepository;
    }

    @Transactional(readOnly = true)
    public PageResponse<ScholarshipSummaryResponse> search(int page, int size, String q,
                                                           String country,
                                                           FundingType fundingType,
                                                           DegreeLevel degreeLevel,
                                                           LocalDate deadlineBefore,
                                                           boolean openOnly) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(
                Sort.Order.asc("deadline"),
                Sort.Order.asc("name")));

        LocalDate today = LocalDate.now();
        Page<Scholarship> result = scholarshipRepository.search(
                trimToNull(q),
                trimToNull(country),
                fundingType,
                degreeLevel,
                deadlineBefore == null ? NO_DEADLINE_LIMIT : deadlineBefore,
                openOnly,
                today,
                pageable);

        return PageResponse.from(result.map(scholarship -> summary(scholarship, today)));
    }

    @Transactional(readOnly = true)
    public ScholarshipSummaryResponse detail(UUID scholarshipId) {
        Scholarship scholarship = scholarshipRepository.findById(scholarshipId)
                .orElseThrow(() -> new ResourceNotFoundException("Scholarship not found"));
        return summary(scholarship, LocalDate.now());
    }

    @Transactional(readOnly = true)
    public List<ScholarshipSummaryResponse> compare(List<UUID> ids) {
        List<UUID> uniqueIds = ids == null ? List.of() : new ArrayList<>(new LinkedHashSet<>(ids));
        if (uniqueIds.size() < MIN_COMPARE || uniqueIds.size() > MAX_COMPARE) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Choose between 2 and 4 scholarships to compare");
        }

        Map<UUID, Scholarship> found = new HashMap<>();
        scholarshipRepository.findAllById(uniqueIds)
                .forEach(scholarship -> found.put(scholarship.getId(), scholarship));

        List<UUID> missing = uniqueIds.stream()
                .filter(id -> !found.containsKey(id))
                .toList();
        if (!missing.isEmpty()) {
            throw new ResourceNotFoundException("One or more scholarships were not found");
        }

        LocalDate today = LocalDate.now();
        return uniqueIds.stream()
                .map(id -> summary(found.get(id), today))
                .toList();
    }

    @Transactional(readOnly = true)
    public ScholarshipFiltersResponse filters() {
        return new ScholarshipFiltersResponse(
                scholarshipRepository.findDistinctCountries(),
                scholarshipRepository.findDistinctProviders());
    }

    /** Summaries for an already-loaded list, used by the shortlist. */
    @Transactional(readOnly = true)
    public List<ScholarshipSummaryResponse> summaries(List<Scholarship> scholarships) {
        LocalDate today = LocalDate.now();
        return scholarships.stream()
                .map(scholarship -> summary(scholarship, today))
                .toList();
    }

    private static ScholarshipSummaryResponse summary(Scholarship scholarship, LocalDate today) {
        long daysUntilDeadline =
                ChronoUnit.DAYS.between(today, scholarship.getDeadline());
        boolean open = daysUntilDeadline >= 0;
        boolean closingSoon = open && daysUntilDeadline <= CLOSING_SOON_DAYS;
        return ScholarshipSummaryResponse.from(
                scholarship, open, closingSoon, daysUntilDeadline);
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
