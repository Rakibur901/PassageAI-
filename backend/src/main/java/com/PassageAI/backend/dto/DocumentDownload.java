package com.PassageAI.backend.dto;

import org.springframework.core.io.Resource;

/** Metadata plus the stored resource for a download response. */
public record DocumentDownload(
        String fileName,
        String contentType,
        Resource resource) {
}
