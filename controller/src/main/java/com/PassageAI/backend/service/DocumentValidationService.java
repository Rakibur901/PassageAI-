package com.PassageAI.backend.service;

import com.PassageAI.backend.dto.DocumentCheckResponse;
import com.PassageAI.backend.dto.DocumentCheckStatus;
import com.PassageAI.backend.dto.DocumentResponse;
import com.PassageAI.backend.dto.RequiredDocumentStatus;
import com.PassageAI.backend.entity.ApplicantProfile;
import com.PassageAI.backend.entity.Application;
import com.PassageAI.backend.entity.Document;
import com.PassageAI.backend.entity.DocumentType;
import com.PassageAI.backend.entity.ValidationStatus;
import com.PassageAI.backend.entity.VisaRequirement;
import com.PassageAI.backend.exception.ResourceNotFoundException;
import com.PassageAI.backend.repository.ApplicantProfileRepository;
import com.PassageAI.backend.repository.ApplicationRepository;
import com.PassageAI.backend.repository.DocumentRepository;
import com.PassageAI.backend.repository.VisaRequirementRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Document validation (F10). Two questions, two entry points:
 *
 * <ul>
 *   <li>{@link #validate(UUID, UUID)} — is one uploaded file usable? Checks the
 *       accepted types, the size limits, that the stored file still exists and
 *       that the document has not expired. The result is written back to the
 *       document so it survives a reload.</li>
 *   <li>{@link #check(UUID, UUID)} — does this application have every document
 *       its destination visa requires? Read-only: it compares the caller's
 *       documents with the country's {@code VisaRequirement}.</li>
 * </ul>
 *
 * Rules live here, never in the controller or the React page.
 */
@Service
public class DocumentValidationService {

    /** Types that are meaningless without an expiry date. */
    private static final Set<DocumentType> EXPIRY_REQUIRED = Set.of(
            DocumentType.PASSPORT,
            DocumentType.LANGUAGE_CERTIFICATE,
            DocumentType.BANK_STATEMENT,
            DocumentType.VISA_FORM);

    private static final DateTimeFormatter NOTE_DATE =
            DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH);

    private final DocumentRepository documentRepository;
    private final ApplicationRepository applicationRepository;
    private final ApplicantProfileRepository profileRepository;
    private final VisaRequirementRepository visaRequirementRepository;
    private final DocumentStorage documentStorage;
    private final Clock clock;

    public DocumentValidationService(DocumentRepository documentRepository,
                                     ApplicationRepository applicationRepository,
                                     ApplicantProfileRepository profileRepository,
                                     VisaRequirementRepository visaRequirementRepository,
                                     DocumentStorage documentStorage,
                                     Clock clock) {
        this.documentRepository = documentRepository;
        this.applicationRepository = applicationRepository;
        this.profileRepository = profileRepository;
        this.visaRequirementRepository = visaRequirementRepository;
        this.documentStorage = documentStorage;
        this.clock = clock;
    }

    /** Validates one of the caller's documents and stores the result on it. */
    @Transactional
    public DocumentResponse validate(UUID userId, UUID documentId) {
        Document document = documentRepository.findByIdAndOwnerId(documentId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Document not found"));
        LocalDate today = LocalDate.now(clock);

        Outcome outcome = inspect(document, today);
        document.markValidation(outcome.status(), outcome.notes());
        return DocumentResponse.from(documentRepository.save(document));
    }

    /** The checklist for one application. Never writes anything. */
    @Transactional(readOnly = true)
    public DocumentCheckResponse check(UUID userId, UUID applicationId) {
        Application application = requireOwnedApplication(userId, applicationId);
        LocalDate today = LocalDate.now(clock);
        List<Document> documents = documentRepository
                .findByOwnerIdOrderByCreatedAtDesc(userId);

        String country = application.getUniversity().getCountry();
        Optional<VisaRequirement> requirement = country == null || country.isBlank()
                ? Optional.empty()
                : visaRequirementRepository.findFirstByCountryIgnoreCase(country);

        List<RequiredDocumentStatus> requirements = new ArrayList<>();
        if (requirement.isPresent()) {
            requirement.get().getRequiredDocuments().stream()
                    .sorted(Comparator.comparing(Enum::name))
                    .forEach(type -> requirements.add(
                            requirementRow(type, documents, today)));
        }

        int requiredCount = requirements.size();
        int satisfiedCount = (int) requirements.stream()
                .filter(RequiredDocumentStatus::satisfied)
                .count();
        int missingCount = requiredCount - satisfiedCount;
        int invalidCount = (int) documents.stream()
                .filter(document -> isInvalid(document, today))
                .count();
        int unvalidatedCount = (int) documents.stream()
                .filter(document -> document.getValidationStatus()
                        == ValidationStatus.NOT_VALIDATED)
                .count();

        DocumentCheckStatus status;
        if (requirement.isEmpty()) {
            status = DocumentCheckStatus.NO_REQUIREMENTS;
        } else if (missingCount > 0) {
            status = DocumentCheckStatus.MISSING_DOCUMENTS;
        } else if (invalidCount > 0) {
            status = DocumentCheckStatus.NEEDS_ATTENTION;
        } else {
            status = DocumentCheckStatus.COMPLETE;
        }

        return new DocumentCheckResponse(
                application.getId(),
                application.getUniversity().getName(),
                application.getProgram().getName(),
                country,
                requirement.map(VisaRequirement::getVisaType).orElse(null),
                status,
                summaryFor(status, requiredCount, satisfiedCount, invalidCount, country),
                requiredCount,
                satisfiedCount,
                missingCount,
                invalidCount,
                unvalidatedCount,
                requirements,
                documents.stream().map(DocumentResponse::from).toList());
    }

    // ---- per document ----------------------------------------------------

    private Outcome inspect(Document document, LocalDate today) {
        List<String> problems = new ArrayList<>();
        List<String> notices = new ArrayList<>();

        if (!DocumentService.ALLOWED_TYPES.containsKey(
                normalise(document.getContentType()))) {
            problems.add("Unsupported file type. Only PDF, JPEG and PNG are accepted.");
        }
        if (document.getSizeBytes() <= 0) {
            problems.add("The file is empty.");
        } else if (document.getSizeBytes() > DocumentService.MAX_FILE_BYTES) {
            problems.add("The file is %s, larger than the 10 MB limit."
                    .formatted(formatBytes(document.getSizeBytes())));
        }
        if (!document.isLocalOnly() && !documentStorage.exists(document.getStoragePath())) {
            problems.add("The stored file is missing. Upload it again.");
        }
        if (document.getExpiryDate() != null && document.isExpired(today)) {
            problems.add(document.isLocalOnly()
                    ? "Expired on %s. Verify a current copy on your device."
                            .formatted(document.getExpiryDate().format(NOTE_DATE))
                    : "Expired on %s. Upload a current copy."
                            .formatted(document.getExpiryDate().format(NOTE_DATE)));
        }
        if (document.getExpiryDate() == null
                && EXPIRY_REQUIRED.contains(document.getType())) {
            notices.add("No expiry date recorded. Add one so this document can be checked.");
        }

        if (!problems.isEmpty()) {
            return new Outcome(ValidationStatus.INVALID, String.join(" ", problems));
        }
        if (!notices.isEmpty()) {
            return new Outcome(ValidationStatus.NEEDS_REVIEW, String.join(" ", notices));
        }
        String mode = document.isLocalOnly() ? "Verified locally (zero-upload). " : "";
        String base = "%s%s, %s.".formatted(mode, labelFor(document.getContentType()),
                formatBytes(document.getSizeBytes()));
        String expiry = document.getExpiryDate() == null
                ? "All checks passed."
                : "Expires %s.".formatted(document.getExpiryDate().format(NOTE_DATE));
        return new Outcome(ValidationStatus.VALID, base + " " + expiry);
    }

    private static boolean isInvalid(Document document, LocalDate today) {
        return document.getValidationStatus() == ValidationStatus.INVALID
                || document.isExpired(today);
    }

    // ---- per application -------------------------------------------------

    private RequiredDocumentStatus requirementRow(DocumentType type,
                                                  List<Document> documents,
                                                  LocalDate today) {
        List<Document> ofType = documents.stream()
                .filter(document -> document.getType() == type)
                .toList();

        Optional<Document> valid = ofType.stream()
                .filter(document -> document.getValidationStatus() == ValidationStatus.VALID)
                .filter(document -> !document.isExpired(today))
                .findFirst();
        if (valid.isPresent()) {
            Document document = valid.get();
            String note = document.getExpiryDate() == null
                    ? "Valid. No expiry date recorded."
                    : "Valid until %s.".formatted(document.getExpiryDate().format(NOTE_DATE));
            return new RequiredDocumentStatus(type, true, document.getId(),
                    document.getFileName(), note);
        }

        if (ofType.isEmpty()) {
            return new RequiredDocumentStatus(type, false, null, null,
                    "No document uploaded yet.");
        }

        Document newest = ofType.getFirst();
        String note;
        if (newest.isExpired(today)) {
            note = "Expired on %s. Upload a current copy."
                    .formatted(newest.getExpiryDate().format(NOTE_DATE));
        } else if (newest.getValidationStatus() == ValidationStatus.NOT_VALIDATED) {
            note = "Uploaded but not checked yet. Run the validation.";
        } else if (newest.getValidationStatus() == ValidationStatus.INVALID) {
            note = newest.getValidationNotes() == null || newest.getValidationNotes().isBlank()
                    ? "Checked and found invalid."
                    : "Invalid: " + newest.getValidationNotes();
        } else {
            note = newest.getValidationNotes() == null || newest.getValidationNotes().isBlank()
                    ? "Needs review before it counts."
                    : "Needs review: " + newest.getValidationNotes();
        }
        return new RequiredDocumentStatus(type, false, newest.getId(),
                newest.getFileName(), note);
    }

    private static String summaryFor(DocumentCheckStatus status, int requiredCount,
                                     int satisfiedCount, int invalidCount, String country) {
        return switch (status) {
            case NO_REQUIREMENTS -> "No visa requirement is on file for %s yet. Your documents are still checked one by one."
                    .formatted(country == null || country.isBlank() ? "this destination" : country);
            case MISSING_DOCUMENTS -> "%d of %d required %s ready. %d still missing or invalid."
                    .formatted(satisfiedCount, requiredCount,
                            plural(requiredCount, "document is", "documents are"),
                            requiredCount - satisfiedCount);
            case NEEDS_ATTENTION -> "All %d required %s ready, but %d uploaded %s invalid or expired."
                    .formatted(requiredCount, plural(requiredCount, "document is", "documents are"),
                            invalidCount, plural(invalidCount, "document is", "documents are"));
            case COMPLETE -> "All %d required %s ready and valid."
                    .formatted(requiredCount, plural(requiredCount, "document is", "documents are"));
        };
    }

    private static String plural(int count, String singular, String pluralForm) {
        return count == 1 ? singular : pluralForm;
    }

    private Application requireOwnedApplication(UUID userId, UUID applicationId) {
        ApplicantProfile profile = profileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found"));
        return applicationRepository.findByIdAndProfileId(applicationId, profile.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Application not found"));
    }

    // ---- formatting ------------------------------------------------------

    private static String normalise(String contentType) {
        if (contentType == null) {
            return "";
        }
        String normalised = contentType.toLowerCase(Locale.ROOT).trim();
        int parameters = normalised.indexOf(';');
        if (parameters >= 0) {
            normalised = normalised.substring(0, parameters).trim();
        }
        return "image/jpg".equals(normalised) ? "image/jpeg" : normalised;
    }

    private static String labelFor(String contentType) {
        return switch (normalise(contentType)) {
            case "application/pdf" -> "PDF";
            case "image/jpeg" -> "JPEG image";
            case "image/png" -> "PNG image";
            default -> "File";
        };
    }

    /** Human readable size, e.g. `248 KB` or `1.4 MB`. */
    private static String formatBytes(long bytes) {
        if (bytes < 1024) {
            return bytes + " B";
        }
        double value = bytes / 1024.0;
        String[] units = {"KB", "MB", "GB"};
        int index = 0;
        while (value >= 1024 && index < units.length - 1) {
            value /= 1024;
            index++;
        }
        String rounded = value >= 10
                ? String.valueOf(Math.round(value))
                : String.valueOf(Math.round(value * 10) / 10.0);
        return rounded + " " + units[index];
    }

    private record Outcome(ValidationStatus status, String notes) {
    }
}
