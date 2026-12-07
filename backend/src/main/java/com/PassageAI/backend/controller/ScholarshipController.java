package com.PassageAI.backend.controller;

import com.PassageAI.backend.dto.PageResponse;
import com.PassageAI.backend.dto.ScholarshipFiltersResponse;
import com.PassageAI.backend.dto.ScholarshipSummaryResponse;
import com.PassageAI.backend.entity.DegreeLevel;
import com.PassageAI.backend.entity.FundingType;
import com.PassageAI.backend.service.ScholarshipService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Applicant-facing scholarship search and comparison (F6). */
@RestController
@RequestMapping("/api/scholarships")
@Validated
public class ScholarshipController {

    private final ScholarshipService scholarshipService;

    public ScholarshipController(ScholarshipService scholarshipService) {
        this.scholarshipService = scholarshipService;
    }

    @GetMapping
    public PageResponse<ScholarshipSummaryResponse> search(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "12") @Min(1) @Max(50) int size,
            @RequestParam(required = false) @Size(max = 120) String q,
            @RequestParam(required = false) @Size(max = 80) String country,
            @RequestParam(required = false) FundingType fundingType,
            @RequestParam(required = false) DegreeLevel degreeLevel,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate deadlineBefore,
            @RequestParam(defaultValue = "false") boolean openOnly) {
        return scholarshipService.search(page, size, q, country, fundingType,
                degreeLevel, deadlineBefore, openOnly);
    }

    @GetMapping("/filters")
    public ScholarshipFiltersResponse filters() {
        return scholarshipService.filters();
    }

    @GetMapping("/compare")
    public List<ScholarshipSummaryResponse> compare(@RequestParam List<UUID> ids) {
        return scholarshipService.compare(ids);
    }

    @GetMapping("/{id}")
    public ScholarshipSummaryResponse detail(@PathVariable UUID id) {
        return scholarshipService.detail(id);
    }
}
