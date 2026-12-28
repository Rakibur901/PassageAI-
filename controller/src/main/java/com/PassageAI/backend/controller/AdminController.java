package com.PassageAI.backend.controller;

import com.PassageAI.backend.dto.AdminStatsResponse;
import com.PassageAI.backend.dto.DepartmentRequest;
import com.PassageAI.backend.dto.DepartmentResponse;
import com.PassageAI.backend.dto.HospitalRequest;
import com.PassageAI.backend.dto.HospitalResponse;
import com.PassageAI.backend.dto.OccupationRequest;
import com.PassageAI.backend.dto.OccupationResponse;
import com.PassageAI.backend.dto.PageResponse;
import com.PassageAI.backend.dto.ProgramRequest;
import com.PassageAI.backend.dto.ProgramResponse;
import com.PassageAI.backend.dto.ScholarshipRequest;
import com.PassageAI.backend.dto.ScholarshipResponse;
import com.PassageAI.backend.dto.UniversityRequest;
import com.PassageAI.backend.dto.UniversityResponse;
import com.PassageAI.backend.dto.UsageStatsResponse;
import com.PassageAI.backend.dto.VisaRequirementRequest;
import com.PassageAI.backend.dto.VisaRequirementResponse;
import com.PassageAI.backend.service.AdminReferenceService;
import com.PassageAI.backend.service.UsageStatsService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Admin reference-data API. Authorization is enforced both here and in
 * {@code SecurityConfig} ({@code /api/admin/**} requires the ADMIN role).
 */
@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
@Validated
public class AdminController {

    private final AdminReferenceService adminReferenceService;
    private final UsageStatsService usageStatsService;

    public AdminController(AdminReferenceService adminReferenceService,
                           UsageStatsService usageStatsService) {
        this.adminReferenceService = adminReferenceService;
        this.usageStatsService = usageStatsService;
    }

    @GetMapping("/stats")
    public AdminStatsResponse stats() {
        return adminReferenceService.stats();
    }

    /** Platform usage counts (F22). */
    @GetMapping("/usage")
    public UsageStatsResponse usage() {
        return usageStatsService.buildStats();
    }

    // ---------------------------------------------------------------- universities

    @GetMapping("/universities")
    public PageResponse<UniversityResponse> listUniversities(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(required = false) @Size(max = 120) String q) {
        return adminReferenceService.listUniversities(page, size, q);
    }

    @GetMapping("/universities/{id}")
    public UniversityResponse getUniversity(@PathVariable UUID id) {
        return adminReferenceService.getUniversity(id);
    }

    @PostMapping("/universities")
    @ResponseStatus(HttpStatus.CREATED)
    public UniversityResponse createUniversity(@Valid @RequestBody UniversityRequest request) {
        return adminReferenceService.createUniversity(request);
    }

    @PutMapping("/universities/{id}")
    public UniversityResponse updateUniversity(@PathVariable UUID id,
                                               @Valid @RequestBody UniversityRequest request) {
        return adminReferenceService.updateUniversity(id, request);
    }

    @DeleteMapping("/universities/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteUniversity(@PathVariable UUID id) {
        adminReferenceService.deleteUniversity(id);
    }

    // -------------------------------------------------------------------- programs

    @GetMapping("/programs")
    public PageResponse<ProgramResponse> listPrograms(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(required = false) @Size(max = 120) String q) {
        return adminReferenceService.listPrograms(page, size, q);
    }

    @GetMapping("/programs/{id}")
    public ProgramResponse getProgram(@PathVariable UUID id) {
        return adminReferenceService.getProgram(id);
    }

    @PostMapping("/programs")
    @ResponseStatus(HttpStatus.CREATED)
    public ProgramResponse createProgram(@Valid @RequestBody ProgramRequest request) {
        return adminReferenceService.createProgram(request);
    }

    @PutMapping("/programs/{id}")
    public ProgramResponse updateProgram(@PathVariable UUID id,
                                         @Valid @RequestBody ProgramRequest request) {
        return adminReferenceService.updateProgram(id, request);
    }

    @DeleteMapping("/programs/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteProgram(@PathVariable UUID id) {
        adminReferenceService.deleteProgram(id);
    }

    // ---------------------------------------------------------------- scholarships

    @GetMapping("/scholarships")
    public PageResponse<ScholarshipResponse> listScholarships(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(required = false) @Size(max = 120) String q) {
        return adminReferenceService.listScholarships(page, size, q);
    }

    @GetMapping("/scholarships/{id}")
    public ScholarshipResponse getScholarship(@PathVariable UUID id) {
        return adminReferenceService.getScholarship(id);
    }

    @PostMapping("/scholarships")
    @ResponseStatus(HttpStatus.CREATED)
    public ScholarshipResponse createScholarship(@Valid @RequestBody ScholarshipRequest request) {
        return adminReferenceService.createScholarship(request);
    }

    @PutMapping("/scholarships/{id}")
    public ScholarshipResponse updateScholarship(@PathVariable UUID id,
                                                 @Valid @RequestBody ScholarshipRequest request) {
        return adminReferenceService.updateScholarship(id, request);
    }

    @DeleteMapping("/scholarships/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteScholarship(@PathVariable UUID id) {
        adminReferenceService.deleteScholarship(id);
    }

    // ----------------------------------------------------------------- occupations

    @GetMapping("/occupations")
    public PageResponse<OccupationResponse> listOccupations(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(required = false) @Size(max = 120) String q) {
        return adminReferenceService.listOccupations(page, size, q);
    }

    @GetMapping("/occupations/{id}")
    public OccupationResponse getOccupation(@PathVariable UUID id) {
        return adminReferenceService.getOccupation(id);
    }

    @PostMapping("/occupations")
    @ResponseStatus(HttpStatus.CREATED)
    public OccupationResponse createOccupation(@Valid @RequestBody OccupationRequest request) {
        return adminReferenceService.createOccupation(request);
    }

    @PutMapping("/occupations/{id}")
    public OccupationResponse updateOccupation(@PathVariable UUID id,
                                               @Valid @RequestBody OccupationRequest request) {
        return adminReferenceService.updateOccupation(id, request);
    }

    @DeleteMapping("/occupations/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteOccupation(@PathVariable UUID id) {
        adminReferenceService.deleteOccupation(id);
    }

    // ------------------------------------------------------------------- hospitals

    @GetMapping("/hospitals")
    public PageResponse<HospitalResponse> listHospitals(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(required = false) @Size(max = 120) String q) {
        return adminReferenceService.listHospitals(page, size, q);
    }

    @GetMapping("/hospitals/{id}")
    public HospitalResponse getHospital(@PathVariable UUID id) {
        return adminReferenceService.getHospital(id);
    }

    @PostMapping("/hospitals")
    @ResponseStatus(HttpStatus.CREATED)
    public HospitalResponse createHospital(@Valid @RequestBody HospitalRequest request) {
        return adminReferenceService.createHospital(request);
    }

    @PutMapping("/hospitals/{id}")
    public HospitalResponse updateHospital(@PathVariable UUID id,
                                           @Valid @RequestBody HospitalRequest request) {
        return adminReferenceService.updateHospital(id, request);
    }

    @DeleteMapping("/hospitals/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteHospital(@PathVariable UUID id) {
        adminReferenceService.deleteHospital(id);
    }

    // ----------------------------------------------------------------- departments

    @GetMapping("/departments")
    public PageResponse<DepartmentResponse> listDepartments(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(required = false) @Size(max = 120) String q) {
        return adminReferenceService.listDepartments(page, size, q);
    }

    @GetMapping("/departments/{id}")
    public DepartmentResponse getDepartment(@PathVariable UUID id) {
        return adminReferenceService.getDepartment(id);
    }

    @PostMapping("/departments")
    @ResponseStatus(HttpStatus.CREATED)
    public DepartmentResponse createDepartment(@Valid @RequestBody DepartmentRequest request) {
        return adminReferenceService.createDepartment(request);
    }

    @PutMapping("/departments/{id}")
    public DepartmentResponse updateDepartment(@PathVariable UUID id,
                                               @Valid @RequestBody DepartmentRequest request) {
        return adminReferenceService.updateDepartment(id, request);
    }

    @DeleteMapping("/departments/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteDepartment(@PathVariable UUID id) {
        adminReferenceService.deleteDepartment(id);
    }

    // ------------------------------------------------------------ visa requirements

    @GetMapping("/visa-requirements")
    public PageResponse<VisaRequirementResponse> listVisaRequirements(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(required = false) @Size(max = 120) String q) {
        return adminReferenceService.listVisaRequirements(page, size, q);
    }

    @GetMapping("/visa-requirements/{id}")
    public VisaRequirementResponse getVisaRequirement(@PathVariable UUID id) {
        return adminReferenceService.getVisaRequirement(id);
    }

    @PostMapping("/visa-requirements")
    @ResponseStatus(HttpStatus.CREATED)
    public VisaRequirementResponse createVisaRequirement(
            @Valid @RequestBody VisaRequirementRequest request) {
        return adminReferenceService.createVisaRequirement(request);
    }

    @PutMapping("/visa-requirements/{id}")
    public VisaRequirementResponse updateVisaRequirement(
            @PathVariable UUID id,
            @Valid @RequestBody VisaRequirementRequest request) {
        return adminReferenceService.updateVisaRequirement(id, request);
    }

    @DeleteMapping("/visa-requirements/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteVisaRequirement(@PathVariable UUID id) {
        adminReferenceService.deleteVisaRequirement(id);
    }
}
