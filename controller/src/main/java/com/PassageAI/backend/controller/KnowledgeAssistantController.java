package com.PassageAI.backend.controller;

import com.PassageAI.backend.dto.RagQueryRequest;
import com.PassageAI.backend.dto.RagQueryResponse;
import com.PassageAI.backend.service.AiClientService;
import com.PassageAI.backend.service.AiQuotaService;
import com.PassageAI.backend.security.UserPrincipal;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Grounded RAG Q&A returning concise answers with official government citations. */
@RestController
@RequestMapping("/api/ai")
@PreAuthorize("isAuthenticated()")
public class KnowledgeAssistantController {

    private final AiClientService aiClientService;
    private final AiQuotaService aiQuotaService;

    public KnowledgeAssistantController(
            AiClientService aiClientService,
            AiQuotaService aiQuotaService) {
        this.aiClientService = aiClientService;
        this.aiQuotaService = aiQuotaService;
    }

    @PostMapping("/ask")
    public RagQueryResponse ask(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody RagQueryRequest request) {
        aiQuotaService.consume(principal.id(), AiQuotaService.Feature.INTERVIEW_TURN);
        return aiClientService.askGrounded(request);
    }
}
