package com.PassageAI.backend.controller;

import com.PassageAI.backend.dto.CollectedUpdateResponse;
import com.PassageAI.backend.dto.CollectionResultResponse;
import com.PassageAI.backend.dto.PageResponse;
import com.PassageAI.backend.dto.ReferenceSourceRequest;
import com.PassageAI.backend.dto.ReferenceSourceResponse;
import com.PassageAI.backend.dto.ReviewUpdateRequest;
import com.PassageAI.backend.security.UserPrincipal;
import com.PassageAI.backend.service.DataCollectionService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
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

/** Collection sources and the updates they queue for review (F23, ADMIN only). */
@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
@Validated
public class DataSourceController {

    private final DataCollectionService dataCollectionService;

    public DataSourceController(DataCollectionService dataCollectionService) {
        this.dataCollectionService = dataCollectionService;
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
}
