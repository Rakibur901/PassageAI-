package com.PassageAI.backend.controller;

import com.PassageAI.backend.dto.PageResponse;
import com.PassageAI.backend.dto.UniversityDetailResponse;
import com.PassageAI.backend.dto.UniversityFiltersResponse;
import com.PassageAI.backend.dto.UniversitySummaryResponse;
import com.PassageAI.backend.entity.DegreeLevel;
import com.PassageAI.backend.security.UserPrincipal;
import com.PassageAI.backend.service.UniversityService;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Applicant-facing university search and comparison (F3). */
@RestController
@RequestMapping("/api/universities")
@Validated
public class UniversityController {

    private final UniversityService universityService;

    public UniversityController(UniversityService universityService) {
        this.universityService = universityService;
    }

    @GetMapping
    public PageResponse<UniversitySummaryResponse> search(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "12") @Min(1) @Max(50) int size,
            @RequestParam(required = false) @Size(max = 120) String q,
            @RequestParam(required = false) @Size(max = 80) String country,
            @RequestParam(required = false) @Size(max = 80) String city,
            @RequestParam(required = false) @Size(max = 120) String program,
            @RequestParam(required = false) DegreeLevel degreeLevel,
            @RequestParam(required = false) @DecimalMin("0.0") @Digits(integer = 12, fraction = 2)
            BigDecimal maxTuition,
            @RequestParam(required = false) @Size(max = 3) String currency) {
        return universityService.search(page, size, q, country, city, program, degreeLevel,
                maxTuition, currency);
    }

    @GetMapping("/filters")
    public UniversityFiltersResponse filters() {
        return universityService.filters();
    }

    @GetMapping("/compare")
    public List<UniversityDetailResponse> compare(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam List<UUID> ids) {
        return universityService.compare(ids, principal == null ? null : principal.id());
    }

    @GetMapping("/{id}")
    public UniversityDetailResponse detail(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID id) {
        return universityService.detail(id, principal == null ? null : principal.id());
    }
}
