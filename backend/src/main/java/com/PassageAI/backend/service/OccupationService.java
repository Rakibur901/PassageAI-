package com.PassageAI.backend.service;

import com.PassageAI.backend.dto.OccupationFiltersResponse;
import com.PassageAI.backend.dto.OccupationResponse;
import com.PassageAI.backend.dto.PageResponse;
import com.PassageAI.backend.entity.DegreeLevel;
import com.PassageAI.backend.entity.DemandLevel;
import com.PassageAI.backend.entity.Occupation;
import com.PassageAI.backend.exception.ApiException;
import com.PassageAI.backend.exception.ResourceNotFoundException;
import com.PassageAI.backend.repository.OccupationRepository;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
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

/** Read-only occupation search for applicants (F4). */
@Service
public class OccupationService {

    public static final int MIN_COMPARE = 2;
    public static final int MAX_COMPARE = 4;

    private final OccupationRepository occupationRepository;

    public OccupationService(OccupationRepository occupationRepository) {
        this.occupationRepository = occupationRepository;
    }

    @Transactional(readOnly = true)
    public PageResponse<OccupationResponse> search(int page, int size, String q, String skill,
                                                  String country, DegreeLevel qualification,
                                                  DemandLevel demandLevel) {
        Pageable pageable = PageRequest.of(page, size,
                Sort.by(Sort.Direction.ASC, "title").and(Sort.by(Sort.Direction.ASC, "id")));
        Page<Occupation> result = occupationRepository.search(
                trimToNull(q),
                trimToNull(skill),
                trimToNull(country),
                demandLevel,
                qualificationsFor(qualification),
                pageable);
        return PageResponse.from(result.map(OccupationResponse::from));
    }

    @Transactional(readOnly = true)
    public OccupationResponse get(UUID id) {
        return occupationRepository.findById(id)
                .map(OccupationResponse::from)
                .orElseThrow(() -> new ResourceNotFoundException("Occupation not found"));
    }

    @Transactional(readOnly = true)
    public List<OccupationResponse> compare(List<UUID> ids) {
        List<UUID> uniqueIds = ids == null ? List.of() : new ArrayList<>(new LinkedHashSet<>(ids));
        if (uniqueIds.size() < MIN_COMPARE || uniqueIds.size() > MAX_COMPARE) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Choose between 2 and 4 occupations to compare");
        }

        Map<UUID, Occupation> found = new LinkedHashMap<>();
        occupationRepository.findAllById(uniqueIds)
                .forEach(occupation -> found.put(occupation.getId(), occupation));

        List<UUID> missing = uniqueIds.stream().filter(id -> !found.containsKey(id)).toList();
        if (!missing.isEmpty()) {
            throw new ResourceNotFoundException("One or more occupations were not found");
        }

        return uniqueIds.stream()
                .map(id -> OccupationResponse.from(found.get(id)))
                .toList();
    }

    @Transactional(readOnly = true)
    public OccupationFiltersResponse filters() {
        return new OccupationFiltersResponse(
                occupationRepository.findDistinctSkills(),
                occupationRepository.findDistinctCountries());
    }

    /**
     * "I have a bachelor" means every occupation requiring a bachelor's or less.
     * No answer means every level.
     */
    static List<DegreeLevel> qualificationsFor(DegreeLevel qualification) {
        if (qualification == null) {
            return List.of(DegreeLevel.values());
        }
        return Arrays.stream(DegreeLevel.values())
                .filter(level -> level.ordinal() <= qualification.ordinal())
                .toList();
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
