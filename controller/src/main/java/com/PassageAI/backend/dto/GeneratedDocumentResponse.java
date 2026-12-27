package com.PassageAI.backend.dto;

import com.PassageAI.backend.entity.Application;
import com.PassageAI.backend.entity.GeneratedDocType;
import com.PassageAI.backend.entity.GeneratedDocument;
import com.PassageAI.backend.entity.GenerationStatus;
import com.PassageAI.backend.entity.Program;
import com.PassageAI.backend.entity.University;
import java.time.Instant;
import java.util.UUID;

/** One saved generated document version returned to the applicant. */
public record GeneratedDocumentResponse(
        UUID id,
        UUID applicationId,
        String universityName,
        String programName,
        GeneratedDocType docType,
        String content,
        int version,
        GenerationStatus status,
        Instant generatedAt,
        Instant createdAt,
        Instant updatedAt) {

    public static GeneratedDocumentResponse from(GeneratedDocument document) {
        Application application = document.getApplication();
        University university = application == null ? null : application.getUniversity();
        Program program = application == null ? null : application.getProgram();
        return new GeneratedDocumentResponse(
                document.getId(),
                application == null ? null : application.getId(),
                university == null ? null : university.getName(),
                program == null ? null : program.getName(),
                document.getDocType(),
                document.getContent(),
                document.getVersion(),
                document.getStatus(),
                document.getGeneratedAt(),
                document.getCreatedAt(),
                document.getUpdatedAt());
    }
}
