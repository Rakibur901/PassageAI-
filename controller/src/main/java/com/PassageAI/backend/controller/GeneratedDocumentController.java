package com.PassageAI.backend.controller;

import com.PassageAI.backend.dto.AiDocumentReviewResponse;
import com.PassageAI.backend.dto.ColdEmailRequest;
import com.PassageAI.backend.dto.ColdEmailResponse;
import com.PassageAI.backend.dto.GenerateDocumentRequest;
import com.PassageAI.backend.dto.GeneratedDocumentResponse;
import com.PassageAI.backend.dto.PageResponse;
import com.PassageAI.backend.dto.ReviewDocumentRequest;
import com.PassageAI.backend.dto.UpdateGeneratedDocumentRequest;
import com.PassageAI.backend.entity.GeneratedDocType;
import com.PassageAI.backend.security.UserPrincipal;
import com.PassageAI.backend.service.DocumentGenerationService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/** The signed-in applicant's AI-generated document drafts (F11). */
@RestController
@RequestMapping("/api/generated-documents")
@PreAuthorize("hasRole('APPLICANT')")
@Validated
public class GeneratedDocumentController {

    private final DocumentGenerationService documentGenerationService;

    public GeneratedDocumentController(
            DocumentGenerationService documentGenerationService) {
        this.documentGenerationService = documentGenerationService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public GeneratedDocumentResponse generate(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody GenerateDocumentRequest request) {
        return documentGenerationService.generate(principal.id(), request);
    }

    @PostMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter generateStream(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody GenerateDocumentRequest request) {
        return documentGenerationService.generateStream(principal.id(), request);
    }

    @PostMapping("/review")
    public AiDocumentReviewResponse review(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody ReviewDocumentRequest request) {
        return documentGenerationService.review(principal.id(), request);
    }

    @PostMapping("/cold-email")
    public ColdEmailResponse generateColdEmail(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody ColdEmailRequest request) {
        return documentGenerationService.generateColdEmail(principal.id(), request);
    }

    @GetMapping
    public PageResponse<GeneratedDocumentResponse> list(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) GeneratedDocType docType,
            @RequestParam(required = false) UUID applicationId,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(50) int size) {
        return documentGenerationService.list(
                principal.id(), docType, applicationId, page, size);
    }

    @GetMapping("/{id}")
    public GeneratedDocumentResponse get(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID id) {
        return documentGenerationService.get(principal.id(), id);
    }

    @PatchMapping("/{id}")
    public GeneratedDocumentResponse update(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID id,
            @Valid @RequestBody UpdateGeneratedDocumentRequest request) {
        return documentGenerationService.update(principal.id(), id, request);
    }
}
