package com.PassageAI.backend.controller;

import com.PassageAI.backend.dto.DepartmentResponse;
import com.PassageAI.backend.dto.HospitalDetailResponse;
import com.PassageAI.backend.dto.HospitalFiltersResponse;
import com.PassageAI.backend.dto.HospitalSummaryResponse;
import com.PassageAI.backend.dto.PageResponse;
import com.PassageAI.backend.service.HospitalService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Applicant-facing hospital and department search (F5). Department comparison
 * lives here too because it is part of the same feature.
 */
@RestController
@Validated
public class HealthcareController {

    private final HospitalService hospitalService;

    public HealthcareController(HospitalService hospitalService) {
        this.hospitalService = hospitalService;
    }

    @GetMapping("/api/hospitals")
    public PageResponse<HospitalSummaryResponse> search(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "12") @Min(1) @Max(50) int size,
            @RequestParam(required = false) @Size(max = 120) String q,
            @RequestParam(required = false) @Size(max = 80) String country,
            @RequestParam(required = false) @Size(max = 80) String city,
            @RequestParam(required = false) @Size(max = 120) String department,
            @RequestParam(required = false) @Size(max = 120) String service) {
        return hospitalService.search(page, size, q, country, city, department, service);
    }

    @GetMapping("/api/hospitals/filters")
    public HospitalFiltersResponse filters() {
        return hospitalService.filters();
    }

    @GetMapping("/api/hospitals/{id}")
    public HospitalDetailResponse detail(@PathVariable UUID id) {
        return hospitalService.detail(id);
    }

    @GetMapping("/api/departments/compare")
    public List<DepartmentResponse> compareDepartments(@RequestParam List<UUID> ids) {
        return hospitalService.compareDepartments(ids);
    }
}
