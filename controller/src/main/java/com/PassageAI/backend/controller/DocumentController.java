package com.PassageAI.backend.controller;

import com.PassageAI.backend.dto.DocumentDownload;
import com.PassageAI.backend.dto.DocumentResponse;
import com.PassageAI.backend.dto.PageResponse;
import com.PassageAI.backend.dto.RegisterLocalDocumentRequest;
import com.PassageAI.backend.dto.UpdateDocumentRequest;
import com.PassageAI.backend.entity.DocumentType;
import com.PassageAI.backend.security.UserPrincipal;
import com.PassageAI.backend.service.DocumentService;
import com.PassageAI.backend.service.DocumentValidationService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.core.io.Resource;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** The signed-in applicant's private document store (F9). */
@RestController
@RequestMapping("/api/documents")
@PreAuthorize("hasRole('APPLICANT')")
@Validated
public class DocumentController {

    private final DocumentService documentService;
    private final DocumentValidationService validationService;

    public DocumentController(DocumentService documentService,
                             DocumentValidationService validationService) {
        this.documentService = documentService;
        this.validationService = validationService;
    }

    /**
     * Zero-upload privacy endpoint: records locally verified metadata (no raw
     * file bytes sent) and immediately runs validation rules so readiness scores
     * update right away.
     */
    @PostMapping("/local")
    @ResponseStatus(HttpStatus.CREATED)
    public DocumentResponse registerLocal(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody RegisterLocalDocumentRequest request) {
        DocumentResponse created = documentService.registerLocal(principal.id(), request);
        return validationService.validate(principal.id(), created.id());
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public DocumentResponse upload(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestPart("file") MultipartFile file,
            @RequestParam DocumentType type,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate expiryDate) {
        return documentService.upload(principal.id(), file, type, expiryDate);
    }

    @GetMapping
    public PageResponse<DocumentResponse> list(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "12") @Min(1) @Max(50) int size,
            @RequestParam(required = false) DocumentType type) {
        return documentService.list(principal.id(), type, page, size);
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<Resource> download(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID id) {
        DocumentDownload download = documentService.download(principal.id(), id);
        ContentDisposition disposition = ContentDisposition.attachment()
                .filename(download.fileName(), StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(download.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .body(download.resource());
    }

    @PatchMapping("/{id}")
    public DocumentResponse update(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID id,
            @Valid @RequestBody UpdateDocumentRequest request) {
        return documentService.update(principal.id(), id, request);
    }

    @PostMapping("/{id}/validate")
    public DocumentResponse validate(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID id) {
        return validationService.validate(principal.id(), id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal UserPrincipal principal,
                       @PathVariable UUID id) {
        documentService.delete(principal.id(), id);
    }
}
