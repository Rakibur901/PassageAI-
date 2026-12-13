package com.PassageAI.backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.PassageAI.backend.dto.DocumentCheckResponse;
import com.PassageAI.backend.dto.DocumentCheckStatus;
import com.PassageAI.backend.dto.DocumentResponse;
import com.PassageAI.backend.dto.RequiredDocumentStatus;
import com.PassageAI.backend.entity.ApplicantProfile;
import com.PassageAI.backend.entity.Application;
import com.PassageAI.backend.entity.DegreeLevel;
import com.PassageAI.backend.entity.Document;
import com.PassageAI.backend.entity.DocumentType;
import com.PassageAI.backend.entity.Program;
import com.PassageAI.backend.entity.Role;
import com.PassageAI.backend.entity.University;
import com.PassageAI.backend.entity.User;
import com.PassageAI.backend.entity.ValidationStatus;
import com.PassageAI.backend.entity.VisaRequirement;
import com.PassageAI.backend.exception.ResourceNotFoundException;
import com.PassageAI.backend.repository.ApplicantProfileRepository;
import com.PassageAI.backend.repository.ApplicationRepository;
import com.PassageAI.backend.repository.DocumentRepository;
import com.PassageAI.backend.repository.VisaRequirementRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class DocumentValidationServiceTest {

    private static final Clock CLOCK =
            Clock.fixed(Instant.parse("2026-12-13T08:00:00Z"), ZoneOffset.UTC);
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 13);
    private static final String COUNTRY = "United Kingdom";

    @Mock
    private DocumentRepository documentRepository;

    @Mock
    private ApplicationRepository applicationRepository;

    @Mock
    private ApplicantProfileRepository profileRepository;

    @Mock
    private VisaRequirementRepository visaRequirementRepository;

    @Mock
    private DocumentStorage documentStorage;

    private DocumentValidationService service() {
        return new DocumentValidationService(documentRepository, applicationRepository,
                profileRepository, visaRequirementRepository, documentStorage, CLOCK);
    }

    // ---- validate --------------------------------------------------------

    @Test
    void aCleanPdfWithAFutureExpiryIsValid() {
        Fixture fixture = fixture();
        Document document = document(fixture.user, DocumentType.PASSPORT, "application/pdf",
                248_000, LocalDate.of(2031, 4, 12));
        when(documentRepository.findByIdAndOwnerId(document.getId(), fixture.user.getId()))
                .thenReturn(Optional.of(document));
        when(documentStorage.exists(document.getStoragePath())).thenReturn(true);
        when(documentRepository.save(any(Document.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        DocumentResponse response = service().validate(fixture.user.getId(), document.getId());

        assertThat(response.validationStatus()).isEqualTo(ValidationStatus.VALID);
        assertThat(response.validationNotes())
                .contains("PDF")
                .contains("Expires 12 Apr 2031");
    }

    @Test
    void anUnsupportedContentTypeIsInvalid() {
        DocumentResponse response = validate(fixture().user,
                DocumentType.CV, "application/msword", 4096, LocalDate.of(2030, 1, 1));

        assertThat(response.validationStatus()).isEqualTo(ValidationStatus.INVALID);
        assertThat(response.validationNotes()).contains("Unsupported file type");
    }

    @Test
    void anEmptyFileIsInvalid() {
        DocumentResponse response = validate(fixture().user,
                DocumentType.CV, "application/pdf", 0, null);

        assertThat(response.validationStatus()).isEqualTo(ValidationStatus.INVALID);
        assertThat(response.validationNotes()).contains("empty");
    }

    @Test
    void aFileOverTenMegabytesIsInvalid() {
        DocumentResponse response = validate(fixture().user,
                DocumentType.CV, "application/pdf", 11L * 1024 * 1024, null);

        assertThat(response.validationStatus()).isEqualTo(ValidationStatus.INVALID);
        assertThat(response.validationNotes()).contains("larger than the 10 MB limit");
    }

    @Test
    void aMissingStoredFileIsInvalid() {
        Fixture fixture = fixture();
        Document document = document(fixture.user, DocumentType.CV, "application/pdf",
                2048, null);
        when(documentRepository.findByIdAndOwnerId(document.getId(), fixture.user.getId()))
                .thenReturn(Optional.of(document));
        when(documentStorage.exists(document.getStoragePath())).thenReturn(false);
        when(documentRepository.save(any(Document.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        DocumentResponse response = service().validate(fixture.user.getId(), document.getId());

        assertThat(response.validationStatus()).isEqualTo(ValidationStatus.INVALID);
        assertThat(response.validationNotes()).contains("stored file is missing");
    }

    @Test
    void anExpiredDocumentIsInvalid() {
        DocumentResponse response = validate(fixture().user,
                DocumentType.PASSPORT, "application/pdf", 2048, TODAY.minusDays(1));

        assertThat(response.validationStatus()).isEqualTo(ValidationStatus.INVALID);
        assertThat(response.validationNotes())
                .contains("Expired on 12 Dec 2026")
                .contains("Upload a current copy");
    }

    @Test
    void aDocumentOnItsExpiryDateIsStillValid() {
        DocumentResponse response = validate(fixture().user,
                DocumentType.PASSPORT, "application/pdf", 2048, TODAY);

        assertThat(response.validationStatus()).isEqualTo(ValidationStatus.VALID);
    }

    @Test
    void aPassportWithoutAnExpiryDateNeedsReview() {
        DocumentResponse response = validate(fixture().user,
                DocumentType.PASSPORT, "application/pdf", 2048, null);

        assertThat(response.validationStatus()).isEqualTo(ValidationStatus.NEEDS_REVIEW);
        assertThat(response.validationNotes()).contains("No expiry date recorded");
    }

    @Test
    void aTranscriptWithoutAnExpiryDateIsStillValid() {
        DocumentResponse response = validate(fixture().user,
                DocumentType.TRANSCRIPT, "application/pdf", 2048, null);

        assertThat(response.validationStatus()).isEqualTo(ValidationStatus.VALID);
        assertThat(response.validationNotes()).contains("All checks passed");
    }

    @Test
    void validatingAnotherApplicantsDocumentIs404() {
        UUID userId = UUID.randomUUID();
        UUID documentId = UUID.randomUUID();
        when(documentRepository.findByIdAndOwnerId(documentId, userId))
                .thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class,
                () -> service().validate(userId, documentId));

        assertThat(exception.getMessage()).isEqualTo("Document not found");
        verify(documentRepository, never()).save(any(Document.class));
    }

    // ---- check -----------------------------------------------------------

    @Test
    void checkReportsNoRequirementsWhenTheCountryIsUnknown() {
        Fixture fixture = fixture();
        when(profileRepository.findByUserId(fixture.user.getId()))
                .thenReturn(Optional.of(fixture.profile));
        when(applicationRepository.findByIdAndProfileId(fixture.application.getId(),
                fixture.profile.getId())).thenReturn(Optional.of(fixture.application));
        when(visaRequirementRepository.findFirstByCountryIgnoreCase(COUNTRY))
                .thenReturn(Optional.empty());
        when(documentRepository.findByOwnerIdOrderByCreatedAtDesc(fixture.user.getId()))
                .thenReturn(List.of());

        DocumentCheckResponse check = service().check(fixture.user.getId(),
                fixture.application.getId());

        assertThat(check.status()).isEqualTo(DocumentCheckStatus.NO_REQUIREMENTS);
        assertThat(check.requirements()).isEmpty();
        assertThat(check.requiredCount()).isZero();
        assertThat(check.summary()).contains(COUNTRY);
    }

    @Test
    void checkMarksSatisfiedMissingExpiredAndUncheckedRows() {
        Fixture fixture = fixture();
        Document passport = document(fixture.user, DocumentType.PASSPORT, "application/pdf",
                2048, LocalDate.of(2031, 4, 12));
        passport.markValidation(ValidationStatus.VALID, "ok");
        Document language = document(fixture.user, DocumentType.LANGUAGE_CERTIFICATE,
                "application/pdf", 2048, LocalDate.of(2026, 1, 1));
        language.markValidation(ValidationStatus.VALID, "ok");
        Document bank = document(fixture.user, DocumentType.BANK_STATEMENT, "application/pdf",
                2048, LocalDate.of(2031, 1, 1));

        stubCheck(fixture, Set.of(DocumentType.PASSPORT, DocumentType.TRANSCRIPT,
                        DocumentType.LANGUAGE_CERTIFICATE, DocumentType.BANK_STATEMENT),
                List.of(bank, language, passport));

        DocumentCheckResponse check = service().check(fixture.user.getId(),
                fixture.application.getId());

        assertThat(check.status()).isEqualTo(DocumentCheckStatus.MISSING_DOCUMENTS);
        assertThat(check.requiredCount()).isEqualTo(4);
        assertThat(check.satisfiedCount()).isEqualTo(1);
        assertThat(check.missingCount()).isEqualTo(3);
        assertThat(check.invalidDocumentCount()).isEqualTo(1);
        assertThat(check.unvalidatedDocumentCount()).isEqualTo(1);
        assertThat(check.summary())
                .isEqualTo("1 of 4 required documents are ready. 3 still missing or invalid.");

        assertThat(row(check, DocumentType.PASSPORT).satisfied()).isTrue();
        assertThat(row(check, DocumentType.PASSPORT).documentId()).isEqualTo(passport.getId());
        assertThat(row(check, DocumentType.PASSPORT).note()).contains("Valid until 12 Apr 2031");

        assertThat(row(check, DocumentType.TRANSCRIPT).satisfied()).isFalse();
        assertThat(row(check, DocumentType.TRANSCRIPT).note()).contains("No document uploaded");

        assertThat(row(check, DocumentType.LANGUAGE_CERTIFICATE).note())
                .contains("Expired on 1 Jan 2026");

        assertThat(row(check, DocumentType.BANK_STATEMENT).note())
                .contains("not checked yet");
    }

    @Test
    void checkIsCompleteWhenEveryRequirementIsValidAndUnexpired() {
        Fixture fixture = fixture();
        Document passport = document(fixture.user, DocumentType.PASSPORT, "application/pdf",
                2048, LocalDate.of(2031, 4, 12));
        passport.markValidation(ValidationStatus.VALID, "ok");
        Document photo = document(fixture.user, DocumentType.PHOTO, "image/jpeg",
                1024, null);
        photo.markValidation(ValidationStatus.VALID, "ok");

        stubCheck(fixture, Set.of(DocumentType.PASSPORT, DocumentType.PHOTO),
                List.of(photo, passport));

        DocumentCheckResponse check = service().check(fixture.user.getId(),
                fixture.application.getId());

        assertThat(check.status()).isEqualTo(DocumentCheckStatus.COMPLETE);
        assertThat(check.satisfiedCount()).isEqualTo(2);
        assertThat(check.missingCount()).isZero();
        assertThat(check.summary()).isEqualTo("All 2 required documents are ready and valid.");
    }

    @Test
    void checkNeedsAttentionWhenAnExtraDocumentIsInvalid() {
        Fixture fixture = fixture();
        Document passport = document(fixture.user, DocumentType.PASSPORT, "application/pdf",
                2048, LocalDate.of(2031, 4, 12));
        passport.markValidation(ValidationStatus.VALID, "ok");
        Document oldCv = document(fixture.user, DocumentType.CV, "application/pdf",
                2048, null);
        oldCv.markValidation(ValidationStatus.INVALID, "Unsupported file type.");

        stubCheck(fixture, Set.of(DocumentType.PASSPORT), List.of(passport, oldCv));

        DocumentCheckResponse check = service().check(fixture.user.getId(),
                fixture.application.getId());

        assertThat(check.status()).isEqualTo(DocumentCheckStatus.NEEDS_ATTENTION);
        assertThat(check.missingCount()).isZero();
        assertThat(check.invalidDocumentCount()).isEqualTo(1);
        assertThat(check.summary())
                .isEqualTo("All 1 required document is ready, but 1 uploaded document is invalid or expired.");
    }

    @Test
    void checkPrefersAValidCopyWhenAnInvalidOneIsNewer() {
        Fixture fixture = fixture();
        Document valid = document(fixture.user, DocumentType.PASSPORT, "application/pdf",
                2048, LocalDate.of(2031, 4, 12));
        valid.markValidation(ValidationStatus.VALID, "ok");
        Document invalid = document(fixture.user, DocumentType.PASSPORT, "image/png",
                2048, LocalDate.of(2031, 4, 12));
        invalid.markValidation(ValidationStatus.INVALID, "The stored file is missing.");

        stubCheck(fixture, Set.of(DocumentType.PASSPORT), List.of(invalid, valid));

        DocumentCheckResponse check = service().check(fixture.user.getId(),
                fixture.application.getId());

        assertThat(row(check, DocumentType.PASSPORT).satisfied()).isTrue();
        assertThat(row(check, DocumentType.PASSPORT).documentId()).isEqualTo(valid.getId());
        assertThat(check.status()).isEqualTo(DocumentCheckStatus.NEEDS_ATTENTION);
    }

    @Test
    void checkRejectsAnApplicationTheCallerDoesNotOwn() {
        Fixture fixture = fixture();
        UUID applicationId = UUID.randomUUID();
        when(profileRepository.findByUserId(fixture.user.getId()))
                .thenReturn(Optional.of(fixture.profile));
        when(applicationRepository.findByIdAndProfileId(applicationId,
                fixture.profile.getId())).thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class,
                () -> service().check(fixture.user.getId(), applicationId));

        assertThat(exception.getMessage()).isEqualTo("Application not found");
        verify(documentRepository, never()).findByOwnerIdOrderByCreatedAtDesc(any());
    }

    // ---- helpers ---------------------------------------------------------

    private DocumentResponse validate(User user, DocumentType type, String contentType,
                                      long size, LocalDate expiry) {
        Document document = document(user, type, contentType, size, expiry);
        when(documentRepository.findByIdAndOwnerId(document.getId(), user.getId()))
                .thenReturn(Optional.of(document));
        when(documentStorage.exists(document.getStoragePath())).thenReturn(true);
        when(documentRepository.save(any(Document.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        return service().validate(user.getId(), document.getId());
    }

    private void stubCheck(Fixture fixture, Set<DocumentType> required,
                           List<Document> documents) {
        VisaRequirement requirement = new VisaRequirement(COUNTRY, "Student Visa (Tier 4)",
                new BigDecimal("13347.00"), "GBP", required, 15, true, "notes");
        when(profileRepository.findByUserId(fixture.user.getId()))
                .thenReturn(Optional.of(fixture.profile));
        when(applicationRepository.findByIdAndProfileId(fixture.application.getId(),
                fixture.profile.getId())).thenReturn(Optional.of(fixture.application));
        when(visaRequirementRepository.findFirstByCountryIgnoreCase(COUNTRY))
                .thenReturn(Optional.of(requirement));
        when(documentRepository.findByOwnerIdOrderByCreatedAtDesc(fixture.user.getId()))
                .thenReturn(documents);
    }

    private static RequiredDocumentStatus row(DocumentCheckResponse check, DocumentType type) {
        return check.requirements().stream()
                .filter(item -> item.type() == type)
                .findFirst()
                .orElseThrow();
    }

    private static Fixture fixture() {
        User user = new User("applicant@example.com", "hash", Role.APPLICANT);
        ReflectionTestUtils.setField(user, "id", UUID.randomUUID());

        ApplicantProfile profile = new ApplicantProfile(user, "Test Applicant");
        ReflectionTestUtils.setField(profile, "id", UUID.randomUUID());

        University university = new University("Test University", COUNTRY, "London",
                null, 10, null, true);
        ReflectionTestUtils.setField(university, "id", UUID.randomUUID());

        Program program = new Program(university, "MSc Computer Science", DegreeLevel.MASTER,
                "Computer Science", 12, new BigDecimal("24000.00"), "GBP", null, null,
                "Fall 2027", LocalDate.of(2027, 3, 1));
        ReflectionTestUtils.setField(program, "id", UUID.randomUUID());

        Application application = new Application(profile, university, program, "Fall 2027");
        ReflectionTestUtils.setField(application, "id", UUID.randomUUID());

        return new Fixture(user, profile, application);
    }

    private static Document document(User owner, DocumentType type, String contentType,
                                     long size, LocalDate expiry) {
        Document document = new Document(owner, type, "document.pdf", contentType, size,
                UUID.randomUUID() + ".pdf", expiry);
        ReflectionTestUtils.setField(document, "id", UUID.randomUUID());
        return document;
    }

    private record Fixture(User user, ApplicantProfile profile, Application application) {
    }
}
