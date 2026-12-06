package com.PassageAI.backend.controller;

import com.PassageAI.backend.dto.OccupationFiltersResponse;
import com.PassageAI.backend.dto.OccupationResponse;
import com.PassageAI.backend.dto.PageResponse;
import com.PassageAI.backend.entity.DegreeLevel;
import com.PassageAI.backend.entity.DemandLevel;
import com.PassageAI.backend.service.OccupationService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Applicant-facing occupation search (F4). */
@RestController
@RequestMapping("/api/occupations")
@Validated
public class CareerController {

    private final OccupationService occupationService;

    public CareerController(OccupationService occupationService) {
        this.occupationService = occupationService;
    }

    @GetMapping
    public PageResponse<OccupationResponse> search(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "12") @Min(1) @Max(50) int size,
            @RequestParam(required = false) @Size(max = 120) String q,
            @RequestParam(required = false) @Size(max = 80) String skill,
            @RequestParam(required = false) @Size(max = 80) String country,
            @RequestParam(required = false) DegreeLevel qualification,
            @RequestParam(required = false) DemandLevel demandLevel) {
        return occupationService.search(page, size, q, skill, country, qualification, demandLevel);
    }

    @GetMapping("/filters")
    public OccupationFiltersResponse filters() {
        return occupationService.filters();
    }

    @GetMapping("/compare")
    public List<OccupationResponse> compare(@RequestParam List<UUID> ids) {
        return occupationService.compare(ids);
    }

    @GetMapping("/{id}")
    public OccupationResponse get(@PathVariable UUID id) {
        return occupationService.get(id);
    }
}
