package com.PassageAI.backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.PassageAI.backend.dto.DocumentResponse;
import com.PassageAI.backend.dto.RegisterLocalDocumentRequest;
import com.PassageAI.backend.entity.Document;
import com.PassageAI.backend.entity.DocumentType;
import com.PassageAI.backend.entity.Role;
import com.PassageAI.backend.entity.User;
import com.PassageAI.backend.entity.ValidationStatus;
import com.PassageAI.backend.exception.ApiException;
import com.PassageAI.backend.repository.ApplicantProfileRepository;
import com.PassageAI.backend.repository.ApplicationRepository;
import com.PassageAI.backend.repository.DocumentRepository;
import com.PassageAI.backend.repository.UserRepository;
import com.PassageAI.backend.repository.VisaRequirementRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ZeroUploadDocumentTest {

    private static final Instant NOW = Instant.parse("2026-12-31T00:00:00Z");

    @Mock
    private DocumentRepository documentRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private DocumentStorage documentStorage;
    @Mock
    private ApplicationRepository applicationRepository;
    @Mock
    private ApplicantProfileRepository profileRepository;
    @Mock
    private VisaRequirementRepository visaRequirementRepository;

    private final UUID userId = UUID.randomUUID();
    private final User owner = new User("student@example.com", "hash", Role.APPLICANT);
    private DocumentService documentService;
    private DocumentValidationService validationService;

    @BeforeEach
    void setUp() {
        documentService = new DocumentService(documentRepository, userRepository, documentStorage);
        validationService = new DocumentValidationService(
                documentRepository,
                applicationRepository,
                profileRepository,
                visaRequirementRepository,
                documentStorage,
                Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void registerLocalSavesMetadataWithoutTouchingStorageAndValidatesCleanly() {
        String sha256 = "a".repeat(64);
        RegisterLocalDocumentRequest request = new RegisterLocalDocumentRequest(
                DocumentType.PASSPORT,
                "passport.pdf",
                "application/pdf",
                450_000L,
                LocalDate.of(2031, 6, 15),
                sha256,
                "https://drive.google.com/file/d/example/view");

        when(userRepository.findById(userId)).thenReturn(Optional.of(owner));
        when(documentRepository.save(any(Document.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        DocumentResponse created = documentService.registerLocal(userId, request);

        assertThat(created.localOnly()).isTrue();
        assertThat(created.fileSha256()).isEqualTo(sha256);
        assertThat(created.externalLink()).isEqualTo("https://drive.google.com/file/d/example/view");
        verify(documentStorage, never()).store(any(), any());

        UUID docId = UUID.randomUUID();
        Document entity = new Document(
                owner,
                DocumentType.PASSPORT,
                "passport.pdf",
                "application/pdf",
                450_000L,
                "local:" + docId,
                LocalDate.of(2031, 6, 15),
                true,
                sha256,
                "https://drive.google.com/file/d/example/view");
        when(documentRepository.findByIdAndOwnerId(docId, userId)).thenReturn(Optional.of(entity));

        DocumentResponse validated = validationService.validate(userId, docId);

        assertThat(validated.validationStatus()).isEqualTo(ValidationStatus.VALID);
        assertThat(validated.validationNotes()).contains("Verified locally (zero-upload)");
        verify(documentStorage, never()).exists(any());
    }

    @Test
    void registerLocalRejectsNonHttpsExternalLinks() {
        RegisterLocalDocumentRequest unsafe = new RegisterLocalDocumentRequest(
                DocumentType.PASSPORT,
                "passport.pdf",
                "application/pdf",
                1000L,
                LocalDate.of(2030, 1, 1),
                null,
                "javascript:alert(1)");

        assertThatThrownBy(() -> documentService.registerLocal(userId, unsafe))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("https://");
    }

    @Test
    void deleteLocalDocumentDoesNotCallCloudStorage() {
        UUID docId = UUID.randomUUID();
        Document localDoc = new Document(
                owner,
                DocumentType.BANK_STATEMENT,
                "statement.pdf",
                "application/pdf",
                120_000L,
                "local:" + docId,
                LocalDate.of(2027, 2, 1),
                true,
                null,
                null);
        when(documentRepository.findByIdAndOwnerId(docId, userId)).thenReturn(Optional.of(localDoc));

        documentService.delete(userId, docId);

        verify(documentStorage, never()).delete(any());
        verify(documentRepository).delete(localDoc);
    }
}
