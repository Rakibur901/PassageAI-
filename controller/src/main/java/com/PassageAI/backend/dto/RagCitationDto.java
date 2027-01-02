package com.PassageAI.backend.dto;

public record RagCitationDto(
        String id,
        String country,
        String title,
        String authority,
        String url,
        String snippet,
        double score,
        String method) {
}
