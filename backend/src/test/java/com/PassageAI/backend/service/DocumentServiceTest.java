package com.PassageAI.backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.PassageAI.backend.dto.DocumentDownload;
import com.PassageAI.backend.dto.DocumentResponse;
import com.PassageAI.backend.dto.PageResponse;
import com.PassageAI.backend.dto.UpdateDocumentRequest;
import com.PassageAI.backend.entity.Document;
import com.PassageAI.backend.entity.DocumentType;
import com.PassageAI.backend.entity.Role;
import com.PassageAI.backend.entity.User;
import com.PassageAI.backend.entity.ValidationStatus;
import com.PassageAI.backend.exception.ApiException;
import com.PassageAI.backend.exception.ResourceNotFoundException;
import com.PassageAI.backend.repository.DocumentRepository;
import com.PassageAI.backend.repository.UserRepository;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.multipart.MultipartFile;

@ExtendWith(MockitoExtension.class)
class DocumentServiceTest {

    private static final byte[] PDF = "%PDF-1.7 test".getBytes(StandardCharsets.UTF_8);

    @Mock
    private DocumentRepository documentRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private DocumentStorage documentStorage;

    @InjectMocks
    private DocumentService documentService;

    // ---- upload ----------------------------------------------------------

    @Test
    void uploadRejectsAnUnsupportedContentType() {
        MultipartFile file = new MockMultipartFile("file", "notes.txt",
                "text/plain", "hello".getBytes(StandardCharsets.UTF_8));

        ApiException exception = assertThrows(ApiException.class,
                () -> documentService.upload(UUID.randomUUID(), file, DocumentType.OTHER, null));

        assertThat(exception.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(exception.getMessage()).contains("PDF, JPEG and PNG");
        verifyNoInteractions(documentRepository, userRepository, documentStorage);
    }

    @Test
    void uploadRejectsAnEmptyFile() {
        MultipartFile file = new MockMultipartFile("file", "passport.pdf",
                "application/pdf", new byte[0]);

        ApiException exception = assertThrows(ApiException.class,
                () -> documentService.upload(UUID.randomUUID(), file, DocumentType.PASSPORT, null));

        assertThat(exception.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(exception.getMessage()).contains("empty");
    }

    @Test
    void uploadRejectsAFileOverTenMegabytes() {
        MultipartFile file = mock(MultipartFile.class);
        when(file.getContentType()).thenReturn("application/pdf");
        when(file.getSize()).thenReturn(DocumentService.MAX_FILE_BYTES + 1);

        ApiException exception = assertThrows(ApiException.class,
                () -> documentService.upload(UUID.randomUUID(), file, DocumentType.PASSPORT, null));

        assertThat(exception.getStatus()).isEqualTo(HttpStatus.PAYLOAD_TOO_LARGE);
        verifyNoInteractions(documentStorage, documentRepository);
    }

    @Test
    void uploadRejectsContentThatDoesNotMatchTheDeclaredType() {
        MultipartFile file = new MockMultipartFile("file", "passport.pdf",
                "application/pdf", "not a pdf".getBytes(StandardCharsets.UTF_8));

        ApiException exception = assertThrows(ApiException.class,
                () -> documentService.upload(UUID.randomUUID(), file, DocumentType.PASSPORT, null));

        assertThat(exception.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(exception.getMessage()).contains("does not match");
        verifyNoInteractions(documentStorage);
    }

    @Test
    void uploadRequiresADocumentType() {
        MultipartFile file = new MockMultipartFile("file", "passport.pdf",
                "application/pdf", PDF);

        ApiException exception = assertThrows(ApiException.class,
                () -> documentService.upload(UUID.randomUUID(), file, null, null));

        assertThat(exception.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(exception.getMessage()).contains("type");
    }

    @Test
    void uploadSanitisesTheFileNameAndStoresUnderAGeneratedKey() {
        UUID userId = UUID.randomUUID();
        User owner = user(userId);
        MultipartFile file = new MockMultipartFile("file",
                "../../etc/passport\u0000.pdf", "application/pdf", PDF);
        when(userRepository.findById(userId)).thenReturn(Optional.of(owner));
        when(documentStorage.store(any(), eq(".pdf"))).thenReturn("key.pdf");
        when(documentRepository.save(any(Document.class))).thenAnswer(invocation -> {
            Document document = invocation.getArgument(0);
            ReflectionTestUtils.setField(document, "id", UUID.randomUUID());
            return document;
        });

        DocumentResponse response = documentService.upload(
                userId, file, DocumentType.PASSPORT, LocalDate.of(2030, 1, 1));

        assertThat(response.fileName()).isEqualTo("passport.pdf");
        assertThat(response.type()).isEqualTo(DocumentType.PASSPORT);
        assertThat(response.contentType()).isEqualTo("application/pdf");
        assertThat(response.sizeBytes()).isEqualTo(PDF.length);
        assertThat(response.validationStatus())
                .isEqualTo(com.PassageAI.backend.entity.ValidationStatus.NOT_VALIDATED);
        verify(documentStorage).store(any(), eq(".pdf"));
    }

    @Test
    void uploadDeletesTheStoredFileWhenSavingFails() {
        UUID userId = UUID.randomUUID();
        when(userRepository.findById(userId)).thenReturn(Optional.of(user(userId)));
        MultipartFile file = new MockMultipartFile("file", "passport.pdf",
                "application/pdf", PDF);
        when(documentStorage.store(any(), eq(".pdf"))).thenReturn("key.pdf");
        when(documentRepository.save(any(Document.class)))
                .thenThrow(new IllegalStateException("database is down"));

        assertThrows(IllegalStateException.class,
                () -> documentService.upload(userId, file, DocumentType.PASSPORT, null));

        verify(documentStorage).delete("key.pdf");
    }

    @Test
    void uploadAcceptsJpegAndPngMagicBytes() {
        byte[] jpeg = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0x00};
        byte[] png = {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x00};
        UUID userId = UUID.randomUUID();
        when(userRepository.findById(userId)).thenReturn(Optional.of(user(userId)));
        when(documentStorage.store(any(), any())).thenReturn("key");
        when(documentRepository.save(any(Document.class))).thenAnswer(invocation -> {
            Document document = invocation.getArgument(0);
            ReflectionTestUtils.setField(document, "id", UUID.randomUUID());
            return document;
        });

        DocumentResponse jpegResponse = documentService.upload(userId,
                new MockMultipartFile("file", "photo.jpg", "image/jpeg", jpeg),
                DocumentType.PHOTO, null);
        DocumentResponse pngResponse = documentService.upload(userId,
                new MockMultipartFile("file", "photo.png", "image/png", png),
                DocumentType.PHOTO, null);

        assertThat(jpegResponse.contentType()).isEqualTo("image/jpeg");
        assertThat(pngResponse.contentType()).isEqualTo("image/png");
    }

    // ---- list ------------------------------------------------------------

    @Test
    void listUsesNewestFirstAndMapsToResponses() {
        UUID userId = UUID.randomUUID();
        User owner = user(userId);
        Document document = document(owner, DocumentType.CV, "cv.pdf", null);
        when(documentRepository.findByOwnerId(eq(userId), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(document)));

        PageResponse<DocumentResponse> response =
                documentService.list(userId, null, 0, 12);

        assertThat(response.content()).hasSize(1);
        assertThat(response.content().getFirst().fileName()).isEqualTo("cv.pdf");

        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(documentRepository).findByOwnerId(eq(userId), pageable.capture());
        Sort sort = pageable.getValue().getSort();
        assertThat(sort.getOrderFor("createdAt"))
                .isNotNull()
                .matches(order -> order.isDescending());
    }

    @Test
    void listFiltersByTypeWhenGiven() {
        UUID userId = UUID.randomUUID();
        when(documentRepository.findByOwnerIdAndType(eq(userId), eq(DocumentType.PASSPORT),
                any(Pageable.class))).thenReturn(new PageImpl<>(List.of()));

        documentService.list(userId, DocumentType.PASSPORT, 0, 12);

        verify(documentRepository).findByOwnerIdAndType(eq(userId),
                eq(DocumentType.PASSPORT), any(Pageable.class));
        verify(documentRepository, never()).findByOwnerId(any(), any());
    }

    @Test
    void listMarksAnExpiredDocument() {
        UUID userId = UUID.randomUUID();
        Document document = document(user(userId), DocumentType.PASSPORT, "old.pdf",
                LocalDate.now().minusDays(1));
        when(documentRepository.findByOwnerId(eq(userId), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(document)));

        DocumentResponse response = documentService.list(userId, null, 0, 12)
                .content().getFirst();

        assertThat(response.expired()).isTrue();
    }

    // ---- update ----------------------------------------------------------

    @Test
    void updateRejectsAnEmptyPatch() {
        ApiException exception = assertThrows(ApiException.class,
                () -> documentService.update(UUID.randomUUID(), UUID.randomUUID(),
                        new UpdateDocumentRequest(null, null, null)));

        assertThat(exception.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
        verifyNoInteractions(documentRepository);
    }

    @Test
    void updateRenamesRetypesAndKeepsTheExtension() {
        UUID userId = UUID.randomUUID();
        UUID documentId = UUID.randomUUID();
        Document document = document(user(userId), DocumentType.CV, "cv.pdf", null);
        when(documentRepository.findByIdAndOwnerId(documentId, userId))
                .thenReturn(Optional.of(document));
        when(documentRepository.save(document)).thenReturn(document);

        DocumentResponse response = documentService.update(userId, documentId,
                new UpdateDocumentRequest("resume", DocumentType.SOP,
                        LocalDate.of(2031, 5, 1)));

        assertThat(response.fileName()).isEqualTo("resume.pdf");
        assertThat(response.type()).isEqualTo(DocumentType.SOP);
        assertThat(response.expiryDate()).isEqualTo(LocalDate.of(2031, 5, 1));
    }

    @Test
    void updatingMetadataResetsAnEarlierValidationResult() {
        UUID userId = UUID.randomUUID();
        UUID documentId = UUID.randomUUID();
        Document document = document(user(userId), DocumentType.CV, "cv.pdf", null);
        document.markValidation(ValidationStatus.VALID, "PDF, 248 KB. All checks passed.");
        when(documentRepository.findByIdAndOwnerId(documentId, userId))
                .thenReturn(Optional.of(document));
        when(documentRepository.save(document)).thenReturn(document);

        DocumentResponse response = documentService.update(userId, documentId,
                new UpdateDocumentRequest(null, null, LocalDate.of(2032, 1, 1)));

        assertThat(response.validationStatus())
                .isEqualTo(ValidationStatus.NOT_VALIDATED);
        assertThat(response.validationNotes()).isNull();
    }

    @Test
    void updateOfAnotherApplicantsDocumentReturns404() {
        UUID userId = UUID.randomUUID();
        UUID documentId = UUID.randomUUID();
        when(documentRepository.findByIdAndOwnerId(documentId, userId))
                .thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class,
                () -> documentService.update(userId, documentId,
                        new UpdateDocumentRequest("x.pdf", null, null)));

        assertThat(exception.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
        verify(documentRepository, never()).save(any());
    }

    // ---- download --------------------------------------------------------

    @Test
    void downloadReturnsTheStoredFile() {
        UUID userId = UUID.randomUUID();
        UUID documentId = UUID.randomUUID();
        Document document = document(user(userId), DocumentType.PASSPORT, "passport.pdf", null);
        Resource resource = new ByteArrayResource(PDF);
        when(documentRepository.findByIdAndOwnerId(documentId, userId))
                .thenReturn(Optional.of(document));
        when(documentStorage.load(document.getStoragePath())).thenReturn(resource);

        DocumentDownload download = documentService.download(userId, documentId);

        assertThat(download.fileName()).isEqualTo("passport.pdf");
        assertThat(download.contentType()).isEqualTo("application/pdf");
        assertThat(download.resource()).isSameAs(resource);
    }

    @Test
    void downloadOfAnotherApplicantsDocumentReturns404() {
        UUID userId = UUID.randomUUID();
        UUID documentId = UUID.randomUUID();
        when(documentRepository.findByIdAndOwnerId(documentId, userId))
                .thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> documentService.download(userId, documentId));
        verifyNoInteractions(documentStorage);
    }

    @Test
    void downloadReportsAMissingFileAs404() {
        UUID userId = UUID.randomUUID();
        UUID documentId = UUID.randomUUID();
        Document document = document(user(userId), DocumentType.CV, "cv.pdf", null);
        when(documentRepository.findByIdAndOwnerId(documentId, userId))
                .thenReturn(Optional.of(document));
        when(documentStorage.load(document.getStoragePath()))
                .thenThrow(new ResourceNotFoundException("Document file is missing"));

        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class,
                () -> documentService.download(userId, documentId));

        assertThat(exception.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    // ---- delete ----------------------------------------------------------

    @Test
    void deleteRemovesTheFileAndTheRow() {
        UUID userId = UUID.randomUUID();
        UUID documentId = UUID.randomUUID();
        Document document = document(user(userId), DocumentType.CV, "cv.pdf", null);
        when(documentRepository.findByIdAndOwnerId(documentId, userId))
                .thenReturn(Optional.of(document));

        documentService.delete(userId, documentId);

        verify(documentStorage).delete(document.getStoragePath());
        verify(documentRepository).delete(document);
    }

    @Test
    void deleteOfAnotherApplicantsDocumentReturns404() {
        UUID userId = UUID.randomUUID();
        UUID documentId = UUID.randomUUID();
        when(documentRepository.findByIdAndOwnerId(documentId, userId))
                .thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> documentService.delete(userId, documentId));
        verifyNoInteractions(documentStorage);
        verify(documentRepository, never()).delete(any());
    }

    // ---- helpers ---------------------------------------------------------

    private static User user(UUID id) {
        User user = new User("applicant@example.com", "hash", Role.APPLICANT);
        ReflectionTestUtils.setField(user, "id", id);
        return user;
    }

    private static Document document(User owner, DocumentType type, String fileName,
                                     LocalDate expiryDate) {
        Document document = new Document(owner, type, fileName, "application/pdf",
                PDF.length, UUID.randomUUID() + ".pdf", expiryDate);
        ReflectionTestUtils.setField(document, "id", UUID.randomUUID());
        return document;
    }
}
