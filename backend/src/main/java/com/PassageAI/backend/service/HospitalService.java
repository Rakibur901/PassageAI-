package com.PassageAI.backend.service;

import com.PassageAI.backend.dto.DepartmentResponse;
import com.PassageAI.backend.dto.HospitalDetailResponse;
import com.PassageAI.backend.dto.HospitalFiltersResponse;
import com.PassageAI.backend.dto.HospitalSummaryResponse;
import com.PassageAI.backend.dto.PageResponse;
import com.PassageAI.backend.entity.Department;
import com.PassageAI.backend.entity.Hospital;
import com.PassageAI.backend.exception.ApiException;
import com.PassageAI.backend.exception.ResourceNotFoundException;
import com.PassageAI.backend.repository.DepartmentRepository;
import com.PassageAI.backend.repository.HospitalRepository;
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

/** Applicant-facing hospital and department search (F5). */
@Service
public class HospitalService {

    public static final int MIN_COMPARE = 2;
    public static final int MAX_COMPARE = 4;

    private final HospitalRepository hospitalRepository;
    private final DepartmentRepository departmentRepository;

    public HospitalService(HospitalRepository hospitalRepository,
                           DepartmentRepository departmentRepository) {
        this.hospitalRepository = hospitalRepository;
        this.departmentRepository = departmentRepository;
    }

    @Transactional(readOnly = true)
    public PageResponse<HospitalSummaryResponse> search(int page, int size, String q,
                                                        String country, String city,
                                                        String department, String service) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(
                Sort.Order.asc("name"),
                Sort.Order.asc("id")));

        Page<Hospital> result = hospitalRepository.search(
                trimToNull(q),
                trimToNull(country),
                trimToNull(city),
                trimToNull(department),
                trimToNull(service),
                pageable);

        Map<UUID, Long> counts = departmentCounts(
                result.getContent().stream().map(Hospital::getId).toList());

        return PageResponse.from(result.map(hospital -> HospitalSummaryResponse.from(
                hospital, counts.getOrDefault(hospital.getId(), 0L))));
    }

    @Transactional(readOnly = true)
    public HospitalDetailResponse detail(UUID hospitalId) {
        Hospital hospital = hospitalRepository.findById(hospitalId)
                .orElseThrow(() -> new ResourceNotFoundException("Hospital not found"));
        List<DepartmentResponse> departments =
                departmentRepository.findByHospitalIdOrderByNameAsc(hospitalId)
                        .stream()
                        .map(DepartmentResponse::from)
                        .toList();
        return HospitalDetailResponse.from(hospital, departments);
    }

    @Transactional(readOnly = true)
    public List<DepartmentResponse> compareDepartments(List<UUID> ids) {
        List<UUID> uniqueIds = ids == null ? List.of() : new ArrayList<>(new LinkedHashSet<>(ids));
        if (uniqueIds.size() < MIN_COMPARE || uniqueIds.size() > MAX_COMPARE) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Choose between 2 and 4 departments to compare");
        }

        Map<UUID, Department> found = new HashMap<>();
        departmentRepository.findAllById(uniqueIds)
                .forEach(department -> found.put(department.getId(), department));

        List<UUID> missing = uniqueIds.stream()
                .filter(id -> !found.containsKey(id))
                .toList();
        if (!missing.isEmpty()) {
            throw new ResourceNotFoundException("One or more departments were not found");
        }

        return uniqueIds.stream()
                .map(id -> DepartmentResponse.from(found.get(id)))
                .toList();
    }

    @Transactional(readOnly = true)
    public HospitalFiltersResponse filters() {
        return new HospitalFiltersResponse(
                hospitalRepository.findDistinctCountries(),
                hospitalRepository.findDistinctCities(),
                departmentRepository.findDistinctNames());
    }

    private Map<UUID, Long> departmentCounts(List<UUID> hospitalIds) {
        Map<UUID, Long> counts = new HashMap<>();
        if (hospitalIds.isEmpty()) {
            return counts;
        }
        for (DepartmentRepository.DepartmentCount count :
                departmentRepository.countByHospitalIds(hospitalIds)) {
            counts.put(count.getHospitalId(), count.getTotal());
        }
        return counts;
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
