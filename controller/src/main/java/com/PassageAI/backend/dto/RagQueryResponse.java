package com.PassageAI.backend.dto;

import java.util.List;

public record RagQueryResponse(
        String answer,
        List<RagCitationDto> citations,
        String retrievalMethod) {
}
