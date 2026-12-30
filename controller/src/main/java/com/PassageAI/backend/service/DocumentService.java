package com.PassageAI.backend.service;

import com.PassageAI.backend.dto.DocumentDownload;
import com.PassageAI.backend.dto.DocumentResponse;
import com.PassageAI.backend.dto.PageResponse;
import com.PassageAI.backend.dto.RegisterLocalDocumentRequest;
import com.PassageAI.backend.dto.UpdateDocumentRequest;
import com.PassageAI.backend.entity.Document;
import com.PassageAI.backend.entity.DocumentType;
import com.PassageAI.backend.entity.User;
import com.PassageAI.backend.exception.ApiException;
import com.PassageAI.backend.exception.ResourceNotFoundException;
import com.PassageAI.backend.repository.DocumentRepository;
import com.PassageAI.backend.repository.UserRepository;
import java.io.IOException;
import java.net.URI;
import java.time.LocalDate;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

/**
 * Applicant document management (F9). Every lookup is scoped to the
 * authenticated user's id, so another applicant's document is always a 404.
 */
@Service
public class DocumentService {

    /** 10 MB, matching the multipart limit in application.properties. */
    public static final long MAX_FILE_BYTES = 10L * 1024 * 1024;

    /**
     * Declared type -> storage extension. Only these file types are accepted.
     * F10's validator reads the same map so the two never disagree.
     */
    static final Map<String, String> ALLOWED_TYPES = Map.of(
            "application/pdf", ".pdf",
            "image/jpeg", ".jpg",
            "image/png", ".png");

    private final DocumentRepository documentRepository;
    private final UserRepository userRepository;
    private final DocumentStorage documentStorage;

    public DocumentService(DocumentRepository documentRepository,
                           UserRepository userRepository,
                           DocumentStorage documentStorage) {
        this.documentRepository = documentRepository;
        this.userRepository = userRepository;
        this.documentStorage = documentStorage;
    }

    @Transactional
    public DocumentResponse upload(UUID userId, MultipartFile file, DocumentType type,
                                   LocalDate expiryDate) {
        if (file == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "A file is required");
        }
        if (type == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "A document type is required");
        }

        String contentType = normaliseContentType(file.getContentType());
        String extension = ALLOWED_TYPES.get(contentType);
        if (extension == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Only PDF, JPEG and PNG files are allowed");
        }

        long size = file.getSize();
        if (size <= 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "The uploaded file is empty");
        }
        if (size > MAX_FILE_BYTES) {
            throw new ApiException(HttpStatus.PAYLOAD_TOO_LARGE,
                    "The file must be 10 MB or smaller");
        }

        byte[] content;
        try {
            content = file.getBytes();
        } catch (IOException exception) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Unable to read the uploaded file");
        }
        if (!matchesSignature(contentType, content)) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "The file content does not match its type");
        }

        User owner = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        String fileName = sanitiseFileName(file.getOriginalFilename(), extension);

        String storageKey = documentStorage.store(content, extension);
        try {
            Document document = new Document(owner, type, fileName, contentType,
                    size, storageKey, expiryDate);
            return DocumentResponse.from(documentRepository.save(document));
        } catch (RuntimeException exception) {
            // Don't leave an orphan file behind when the row cannot be saved.
            documentStorage.delete(storageKey);
            throw exception;
        }
    }

    /**
     * Registers a zero-upload document record checked locally in the user's browser.
     * No binary bytes are uploaded or persisted on the server.
     */
    @Transactional
    public DocumentResponse registerLocal(UUID userId, RegisterLocalDocumentRequest request) {
        String contentType = normaliseContentType(request.contentType());
        String extension = ALLOWED_TYPES.get(contentType);
        if (extension == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Only PDF, JPEG and PNG files are allowed");
        }
        if (request.sizeBytes() <= 0 || request.sizeBytes() > MAX_FILE_BYTES) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "The file must be between 1 byte and 10 MB");
        }
        String validatedLink = validateExternalLink(request.externalLink());

        User owner = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        String fileName = sanitiseFileName(request.fileName(), extension);
        String placeholderKey = "local:" + UUID.randomUUID();

        Document document = new Document(
                owner,
                request.type(),
                fileName,
                contentType,
                request.sizeBytes(),
                placeholderKey,
                request.expiryDate(),
                true,
                request.fileSha256(),
                validatedLink);
        return DocumentResponse.from(documentRepository.save(document));
    }

    @Transactional(readOnly = true)
    public PageResponse<DocumentResponse> list(UUID userId, DocumentType type,
                                               int page, int size) {
        Pageable pageable = PageRequest.of(page, size,
                Sort.by(Sort.Order.desc("createdAt")));
        Page<Document> documents = type == null
                ? documentRepository.findByOwnerId(userId, pageable)
                : documentRepository.findByOwnerIdAndType(userId, type, pageable);
        return PageResponse.from(documents.map(DocumentResponse::from));
    }

    @Transactional(readOnly = true)
    public DocumentDownload download(UUID userId, UUID documentId) {
        Document document = requireOwned(userId, documentId);
        if (document.isLocalOnly()) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "This document is stored only on your device (zero-upload privacy mode)");
        }
        return new DocumentDownload(
                document.getFileName(),
                document.getContentType(),
                documentStorage.load(document.getStoragePath()));
    }

    @Transactional
    public DocumentResponse update(UUID userId, UUID documentId,
                                   UpdateDocumentRequest request) {
        if (request.fileName() == null && request.type() == null
                && request.expiryDate() == null && request.externalLink() == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Provide a file name, type, expiry date or personal link to update");
        }

        Document document = requireOwned(userId, documentId);
        String fileName = request.fileName() == null
                ? null
                : sanitiseFileName(request.fileName(), extensionFor(document.getContentType()));
        if (fileName != null || request.type() != null || request.expiryDate() != null) {
            document.updateMetadata(fileName, request.type(), request.expiryDate());
        }
        if (request.externalLink() != null) {
            document.updateExternalLink(
                    request.externalLink().isEmpty() ? null : validateExternalLink(request.externalLink()));
        }
        return DocumentResponse.from(documentRepository.save(document));
    }

    @Transactional
    public void delete(UUID userId, UUID documentId) {
        Document document = requireOwned(userId, documentId);
        if (!document.isLocalOnly()) {
            documentStorage.delete(document.getStoragePath());
        }
        documentRepository.delete(document);
    }

    static String validateExternalLink(String rawLink) {
        if (rawLink == null || rawLink.isBlank()) {
            return null;
        }
        try {
            URI uri = URI.create(rawLink.trim());
            if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null || uri.getHost().isBlank()) {
                throw new ApiException(HttpStatus.BAD_REQUEST,
                        "Personal cloud links must use https:// (for example Google Drive or OneDrive)");
            }
            return uri.toString();
        } catch (IllegalArgumentException exception) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Personal cloud link is not a valid HTTPS URL");
        }
    }

    private Document requireOwned(UUID userId, UUID documentId) {
        return documentRepository.findByIdAndOwnerId(documentId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Document not found"));
    }

    private static String extensionFor(String contentType) {
        String extension = ALLOWED_TYPES.get(contentType);
        return extension == null ? "" : extension;
    }

    private static String normaliseContentType(String contentType) {
        if (contentType == null) {
            return "";
        }
        String normalised = contentType.toLowerCase(Locale.ROOT).trim();
        int parameters = normalised.indexOf(';');
        if (parameters >= 0) {
            normalised = normalised.substring(0, parameters).trim();
        }
        // Some browsers report the non-standard image/jpg.
        return "image/jpg".equals(normalised) ? "image/jpeg" : normalised;
    }

    /**
     * Rejects a spoofed upload: the declared type must match the file's magic
     * bytes. Cheap, and stops a renamed executable from being stored.
     */
    private static boolean matchesSignature(String contentType, byte[] content) {
        return switch (contentType) {
            case "application/pdf" -> startsWith(content, 0x25, 0x50, 0x44, 0x46);
            case "image/jpeg" -> startsWith(content, 0xFF, 0xD8, 0xFF);
            case "image/png" -> startsWith(content, 0x89, 0x50, 0x4E, 0x47,
                    0x0D, 0x0A, 0x1A, 0x0A);
            default -> false;
        };
    }

    private static boolean startsWith(byte[] content, int... signature) {
        if (content.length < signature.length) {
            return false;
        }
        for (int index = 0; index < signature.length; index++) {
            if ((content[index] & 0xFF) != signature[index]) {
                return false;
            }
        }
        return true;
    }

    /**
     * The client's original name is untrusted, so it is display-only: strip any
     * path, control characters and surrounding whitespace, and cap the length.
     */
    static String sanitiseFileName(String original, String extension) {
        String name = original == null ? "" : original.replace('\\', '/');
        int lastSlash = name.lastIndexOf('/');
        if (lastSlash >= 0) {
            name = name.substring(lastSlash + 1);
        }
        name = name.replaceAll("\\p{Cntrl}", "").trim();
        if (name.isEmpty()) {
            name = "document" + extension;
        } else if (!hasExtension(name) && !extension.isEmpty()) {
            name = name + extension;
        }
        if (name.length() > 255) {
            int keep = Math.max(1, 255 - extension.length());
            String base = name.substring(0, keep);
            name = base + extension;
        }
        return name;
    }

    private static boolean hasExtension(String name) {
        int dot = name.lastIndexOf('.');
        return dot > 0 && dot < name.length() - 1;
    }
}
