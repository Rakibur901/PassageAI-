package com.PassageAI.backend.controller;

import com.PassageAI.backend.dto.CollectedUpdateResponse;
import com.PassageAI.backend.dto.CollectionResultResponse;
import com.PassageAI.backend.dto.PageResponse;
import com.PassageAI.backend.dto.ReferenceSourceRequest;
import com.PassageAI.backend.dto.ReferenceSourceResponse;
import com.PassageAI.backend.dto.ReviewUpdateRequest;
import com.PassageAI.backend.dto.VerificationRequest;
import com.PassageAI.backend.dto.VerificationResponse;
import com.PassageAI.backend.entity.ReferenceDataType;
import com.PassageAI.backend.security.UserPrincipal;
import com.PassageAI.backend.service.DataCollectionService;
import com.PassageAI.backend.service.VerificationService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Where reference data comes from and whether it was checked: collection sources
 * and their updates (F23), and verification (F24). ADMIN only.
 */
@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
@Validated
public class DataSourceController {

    private final DataCollectionService dataCollectionService;
    private final VerificationService verificationService;

    public DataSourceController(DataCollectionService dataCollectionService,
                                VerificationService verificationService) {
        this.dataCollectionService = dataCollectionService;
        this.verificationService = verificationService;
    }

    @GetMapping("/sources")
    public PageResponse<ReferenceSourceResponse> listSources(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return dataCollectionService.listSources(page, size);
    }

    @PostMapping("/sources")
    @ResponseStatus(HttpStatus.CREATED)
    public ReferenceSourceResponse createSource(
            @Valid @RequestBody ReferenceSourceRequest request) {
        return dataCollectionService.createSource(request);
    }

    @PutMapping("/sources/{id}")
    public ReferenceSourceResponse updateSource(
            @PathVariable UUID id,
            @Valid @RequestBody ReferenceSourceRequest request) {
        return dataCollectionService.updateSource(id, request);
    }

    @DeleteMapping("/sources/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteSource(@PathVariable UUID id) {
        dataCollectionService.deleteSource(id);
    }

    @PostMapping("/sources/{id}/collect")
    public CollectionResultResponse collect(@PathVariable UUID id) {
        return dataCollectionService.collect(id);
    }

    @GetMapping("/collected-updates")
    public PageResponse<CollectedUpdateResponse> listUpdates(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return dataCollectionService.listPendingUpdates(page, size);
    }

    @PatchMapping("/collected-updates/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void review(@AuthenticationPrincipal UserPrincipal principal,
                       @PathVariable UUID id,
                       @Valid @RequestBody ReviewUpdateRequest request) {
        dataCollectionService.review(principal.id(), id, request.approved());
    }

    @GetMapping("/verifications")
    public PageResponse<VerificationResponse> listVerifications(
            @RequestParam ReferenceDataType type,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(required = false) @Size(max = 120) String q) {
        return verificationService.list(type, page, size, q);
    }

    @PatchMapping("/verifications/{type}/{targetId}")
    public VerificationResponse verify(@AuthenticationPrincipal UserPrincipal principal,
                                       @PathVariable ReferenceDataType type,
                                       @PathVariable UUID targetId,
                                       @Valid @RequestBody VerificationRequest request) {
        return verificationService.check(principal.id(), type, targetId, request);
    }
}
