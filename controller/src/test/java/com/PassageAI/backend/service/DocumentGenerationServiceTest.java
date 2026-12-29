package com.PassageAI.backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.PassageAI.backend.dto.AiDocumentRequest;
import com.PassageAI.backend.dto.GenerateDocumentRequest;
import com.PassageAI.backend.dto.GeneratedDocumentResponse;
import com.PassageAI.backend.dto.PageResponse;
import com.PassageAI.backend.dto.UpdateGeneratedDocumentRequest;
import com.PassageAI.backend.entity.ApplicantProfile;
import com.PassageAI.backend.entity.Application;
import com.PassageAI.backend.entity.DegreeLevel;
import com.PassageAI.backend.entity.Education;
import com.PassageAI.backend.entity.GeneratedDocType;
import com.PassageAI.backend.entity.GeneratedDocument;
import com.PassageAI.backend.entity.GenerationStatus;
import com.PassageAI.backend.entity.LanguageTest;
import com.PassageAI.backend.entity.LanguageTestType;
import com.PassageAI.backend.entity.Program;
import com.PassageAI.backend.entity.Role;
import com.PassageAI.backend.entity.University;
import com.PassageAI.backend.entity.User;
import com.PassageAI.backend.entity.WorkExperience;
import com.PassageAI.backend.exception.ApiException;
import com.PassageAI.backend.exception.ResourceNotFoundException;
import com.PassageAI.backend.repository.ApplicantProfileRepository;
import com.PassageAI.backend.repository.ApplicationRepository;
import com.PassageAI.backend.repository.GeneratedDocumentRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.support.TransactionOperations;

@ExtendWith(MockitoExtension.class)
class DocumentGenerationServiceTest {

    private static final Clock CLOCK =
            Clock.fixed(Instant.parse("2026-12-21T08:00:00Z"), ZoneOffset.UTC);

    @Mock
    private GeneratedDocumentRepository documentRepository;

    @Mock
    private ApplicantProfileRepository profileRepository;

    @Mock
    private ApplicationRepository applicationRepository;

    @Mock
    private AiClientService aiClientService;

    private DocumentGenerationService service() {
        return new DocumentGenerationService(documentRepository, profileRepository,
                applicationRepository, aiClientService,
                TransactionOperations.withoutTransaction(), CLOCK);
    }

    // ---- generate ---------------------------------------------------------

    @Test
    void generateSavesDraftV1WithAiContentSnapshotAndContractFields() {
        Fixture fixture = fixture();
        when(profileRepository.findByUserId(fixture.user().getId()))
                .thenReturn(Optional.of(fixture.profile()));
        when(applicationRepository.findByIdAndProfileId(
                fixture.application().getId(), fixture.profile().getId()))
                .thenReturn(Optional.of(fixture.application()));
        when(aiClientService.generateDocument(any(AiDocumentRequest.class)))
                .thenReturn("Generated statement of purpose");
        when(documentRepository.findFirstByProfileIdAndDocTypeOrderByVersionDesc(
                fixture.profile().getId(), GeneratedDocType.SOP))
                .thenReturn(Optional.empty());
        when(documentRepository.save(any(GeneratedDocument.class)))
                .thenAnswer(invocation -> {
                    GeneratedDocument saved = invocation.getArgument(0);
                    ReflectionTestUtils.setField(saved, "id", UUID.randomUUID());
                    return saved;
                });

        GeneratedDocumentResponse response = service().generate(
                fixture.user().getId(),
                new GenerateDocumentRequest(GeneratedDocType.SOP,
                        fixture.application().getId(), "Keep it focused"));

        assertThat(response.status()).isEqualTo(GenerationStatus.DRAFT);
        assertThat(response.version()).isEqualTo(1);
        assertThat(response.content()).isEqualTo("Generated statement of purpose");
        assertThat(response.generatedAt()).isEqualTo(Instant.now(CLOCK));
        assertThat(response.applicationId()).isEqualTo(fixture.application().getId());
        assertThat(response.universityName()).isEqualTo("King's College London");
        assertThat(response.programName()).isEqualTo("MSc Computer Science");

        ArgumentCaptor<AiDocumentRequest> requestCaptor =
                ArgumentCaptor.forClass(AiDocumentRequest.class);
        verify(aiClientService).generateDocument(requestCaptor.capture());
        AiDocumentRequest aiRequest = requestCaptor.getValue();
        assertThat(aiRequest.documentType()).isEqualTo("SOP");
        assertThat(aiRequest.extraNotes()).isEqualTo("Keep it focused");
        assertThat(aiRequest.profile())
                .containsEntry("fullName", "Test Applicant")
                .containsEntry("nationality", "Bangladesh")
                .containsEntry("countryOfResidence", "Bangladesh")
                .containsEntry("targetCountry", "United Kingdom")
                .containsEntry("targetDegreeLevel", "MASTER")
                .containsEntry("targetField", "Computer Science")
                .containsEntry("intendedIntake", "Fall 2027");
        assertThat(aiRequest.application())
                .containsEntry("universityName", "King's College London")
                .containsEntry("programName", "MSc Computer Science")
                .containsEntry("country", "United Kingdom")
                .containsEntry("targetIntake", "Fall 2027");

        assertThat(educationsOf(aiRequest)).singleElement()
                .satisfies(education -> {
                    assertThat(education)
                            .containsEntry("institution", "BRAC University")
                            .containsEntry("degreeLevel", "BACHELOR")
                            .containsEntry("fieldOfStudy", "Computer Science")
                            .containsEntry("country", "Bangladesh")
                            .containsEntry("startDate", "2018-01-01")
                            .containsEntry("endDate", "2022-05-01")
                            .containsEntry("gpa", new BigDecimal("3.80"))
                            .containsEntry("gradingScale", new BigDecimal("4.00"));
                });
        assertThat(workExperiencesOf(aiRequest)).singleElement()
                .satisfies(work -> {
                    assertThat(work)
                            .containsEntry("employer", "Acme Ltd")
                            .containsEntry("jobTitle", "Software Engineer")
                            .containsEntry("startDate", "2025-01-01")
                            .containsEntry("endDate", null)
                            .containsEntry("current", true)
                            .containsEntry("description", "Built internal tools");
                });
        assertThat(languageTestsOf(aiRequest)).singleElement()
                .satisfies(test -> {
                    assertThat(test)
                            .containsEntry("testType", "IELTS")
                            .containsEntry("overallScore", new BigDecimal("7.50"))
                            .containsEntry("testDate", "2025-02-01")
                            .containsEntry("expiryDate", "2027-02-01");
                });

        ArgumentCaptor<GeneratedDocument> documentCaptor =
                ArgumentCaptor.forClass(GeneratedDocument.class);
        verify(documentRepository).save(documentCaptor.capture());
        GeneratedDocument saved = documentCaptor.getValue();
        assertThat(saved.getProfile()).isSameAs(fixture.profile());
        assertThat(saved.getApplication()).isSameAs(fixture.application());
        assertThat(saved.getDocType()).isEqualTo(GeneratedDocType.SOP);
        assertThat(saved.getContent()).isEqualTo("Generated statement of purpose");
        assertThat(saved.getVersion()).isEqualTo(1);
        assertThat(saved.getStatus()).isEqualTo(GenerationStatus.DRAFT);
        assertThat(saved.getGeneratedAt()).isEqualTo(Instant.now(CLOCK));
        assertThat(saved.getInputs())
                .contains("\"documentType\":\"SOP\"")
                .contains("\"fullName\":\"Test Applicant\"")
                .contains("\"universityName\":\"King's College London\"")
                .contains("\"testType\":\"IELTS\"");
    }

    @Test
    void generateWithoutAnApplicationKeepsApplicationFieldsNull() {
        Fixture fixture = fixture();
        when(profileRepository.findByUserId(fixture.user().getId()))
                .thenReturn(Optional.of(fixture.profile()));
        when(aiClientService.generateDocument(any(AiDocumentRequest.class)))
                .thenReturn("Cover letter text");
        when(documentRepository.findFirstByProfileIdAndDocTypeOrderByVersionDesc(
                fixture.profile().getId(), GeneratedDocType.COVER_LETTER))
                .thenReturn(Optional.empty());
        when(documentRepository.save(any(GeneratedDocument.class)))
                .thenAnswer(invocation -> {
                    GeneratedDocument saved = invocation.getArgument(0);
                    ReflectionTestUtils.setField(saved, "id", UUID.randomUUID());
                    return saved;
                });

        GeneratedDocumentResponse response = service().generate(
                fixture.user().getId(),
                new GenerateDocumentRequest(GeneratedDocType.COVER_LETTER, null, null));

        assertThat(response.applicationId()).isNull();
        assertThat(response.universityName()).isNull();
        assertThat(response.programName()).isNull();
        ArgumentCaptor<AiDocumentRequest> requestCaptor =
                ArgumentCaptor.forClass(AiDocumentRequest.class);
        verify(aiClientService).generateDocument(requestCaptor.capture());
        assertThat(requestCaptor.getValue().application()).isNull();
        verifyNoInteractions(applicationRepository);
    }

    @Test
    void secondGenerationForTheSameDocTypeStoresVersionTwo() {
        Fixture fixture = fixture();
        when(profileRepository.findByUserId(fixture.user().getId()))
                .thenReturn(Optional.of(fixture.profile()));
        when(aiClientService.generateDocument(any(AiDocumentRequest.class)))
                .thenReturn("First draft", "Second draft");
        GeneratedDocument existing = new GeneratedDocument(
                fixture.profile(), null, GeneratedDocType.SOP, "{}", "First draft",
                1, GenerationStatus.DRAFT, Instant.now(CLOCK));
        when(documentRepository.findFirstByProfileIdAndDocTypeOrderByVersionDesc(
                fixture.profile().getId(), GeneratedDocType.SOP))
                .thenReturn(Optional.empty(), Optional.of(existing));
        when(documentRepository.save(any(GeneratedDocument.class)))
                .thenAnswer(invocation -> {
                    GeneratedDocument saved = invocation.getArgument(0);
                    ReflectionTestUtils.setField(saved, "id", UUID.randomUUID());
                    return saved;
                });

        GenerateDocumentRequest request =
                new GenerateDocumentRequest(GeneratedDocType.SOP, null, null);
        GeneratedDocumentResponse first = service().generate(fixture.user().getId(), request);
        GeneratedDocumentResponse second = service().generate(fixture.user().getId(), request);

        assertThat(first.version()).isEqualTo(1);
        assertThat(second.version()).isEqualTo(2);
        ArgumentCaptor<GeneratedDocument> captor =
                ArgumentCaptor.forClass(GeneratedDocument.class);
        verify(documentRepository, times(2)).save(captor.capture());
        assertThat(captor.getAllValues())
                .extracting(GeneratedDocument::getVersion)
                .containsExactly(1, 2);
    }

    @Test
    void generateWithoutAProfileIsNotFoundWithClearMessage() {
        UUID userId = UUID.randomUUID();
        when(profileRepository.findByUserId(userId)).thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> service().generate(userId,
                        new GenerateDocumentRequest(GeneratedDocType.SOP, null, null)));

        assertThat(exception.getMessage())
                .isEqualTo("Create your profile before generating documents");
        assertThat(exception.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
        verifyNoInteractions(aiClientService, documentRepository, applicationRepository);
    }

    @Test
    void generateWithAnotherApplicantsApplicationIsNotFound() {
        Fixture fixture = fixture();
        UUID foreignApplicationId = UUID.randomUUID();
        when(profileRepository.findByUserId(fixture.user().getId()))
                .thenReturn(Optional.of(fixture.profile()));
        when(applicationRepository.findByIdAndProfileId(
                foreignApplicationId, fixture.profile().getId()))
                .thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> service().generate(fixture.user().getId(),
                        new GenerateDocumentRequest(
                                GeneratedDocType.SOP, foreignApplicationId, null)));

        assertThat(exception.getMessage()).isEqualTo("Application not found");
        verifyNoInteractions(aiClientService, documentRepository);
    }

    @Test
    void aiFailurePropagatesAndNothingIsSaved() {
        Fixture fixture = fixture();
        when(profileRepository.findByUserId(fixture.user().getId()))
                .thenReturn(Optional.of(fixture.profile()));
        when(aiClientService.generateDocument(any(AiDocumentRequest.class)))
                .thenThrow(new ApiException(HttpStatus.BAD_GATEWAY,
                        "The AI service could not complete the request."));

        ApiException exception = assertThrows(ApiException.class,
                () -> service().generate(fixture.user().getId(),
                        new GenerateDocumentRequest(GeneratedDocType.SOP, null, null)));

        assertThat(exception.getStatus()).isEqualTo(HttpStatus.BAD_GATEWAY);
        assertThat(exception.getMessage()).contains("could not complete");
        verifyNoInteractions(documentRepository);
        verify(documentRepository, never()).save(any());
    }

    // ---- get / update / ownership ----------------------------------------

    @Test
    void getReturnsTheOwnedDocument() {
        Fixture fixture = fixture();
        GeneratedDocument document = document(fixture, GeneratedDocType.SOP, 2);
        when(profileRepository.findByUserId(fixture.user().getId()))
                .thenReturn(Optional.of(fixture.profile()));
        when(documentRepository.findByIdAndProfileId(
                document.getId(), fixture.profile().getId()))
                .thenReturn(Optional.of(document));

        GeneratedDocumentResponse response =
                service().get(fixture.user().getId(), document.getId());

        assertThat(response.id()).isEqualTo(document.getId());
        assertThat(response.content()).isEqualTo("Generated content");
        assertThat(response.version()).isEqualTo(2);
        assertThat(response.docType()).isEqualTo(GeneratedDocType.SOP);
    }

    @Test
    void getAnotherApplicantsDocumentIsNotFound() {
        Fixture fixture = fixture();
        UUID documentId = UUID.randomUUID();
        when(profileRepository.findByUserId(fixture.user().getId()))
                .thenReturn(Optional.of(fixture.profile()));
        when(documentRepository.findByIdAndProfileId(
                documentId, fixture.profile().getId()))
                .thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> service().get(fixture.user().getId(), documentId));

        assertThat(exception.getMessage()).isEqualTo("Generated document not found");
        assertThat(exception.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void getWithoutAProfileIsNotFound() {
        UUID userId = UUID.randomUUID();
        when(profileRepository.findByUserId(userId)).thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> service().get(userId, UUID.randomUUID()));

        assertThat(exception.getMessage()).isEqualTo("Generated document not found");
        verifyNoInteractions(documentRepository);
    }

    @Test
    void updateTrimsContent() {
        Fixture fixture = fixture();
        GeneratedDocument document = document(fixture, GeneratedDocType.SOP, 1);
        when(profileRepository.findByUserId(fixture.user().getId()))
                .thenReturn(Optional.of(fixture.profile()));
        when(documentRepository.findByIdAndProfileId(
                document.getId(), fixture.profile().getId()))
                .thenReturn(Optional.of(document));
        when(documentRepository.save(document)).thenReturn(document);

        GeneratedDocumentResponse response = service().update(
                fixture.user().getId(), document.getId(),
                new UpdateGeneratedDocumentRequest("  Edited content  ", null));

        assertThat(response.content()).isEqualTo("Edited content");
        assertThat(response.status()).isEqualTo(GenerationStatus.DRAFT);
        assertThat(document.getContent()).isEqualTo("Edited content");
    }

    @Test
    void updateRejectsBlankContent() {
        ApiException exception = assertThrows(ApiException.class,
                () -> service().update(UUID.randomUUID(), UUID.randomUUID(),
                        new UpdateGeneratedDocumentRequest("   ", null)));

        assertThat(exception.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(exception.getMessage()).contains("blank");
        verifyNoInteractions(profileRepository, documentRepository);
    }

    @Test
    void updateRejectsAnEmptyPatch() {
        ApiException exception = assertThrows(ApiException.class,
                () -> service().update(UUID.randomUUID(), UUID.randomUUID(),
                        new UpdateGeneratedDocumentRequest(null, null)));

        assertThat(exception.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
        verifyNoInteractions(profileRepository, documentRepository);
    }

    @Test
    void updateCanMarkADocumentFinal() {
        Fixture fixture = fixture();
        GeneratedDocument document = document(fixture, GeneratedDocType.SOP, 1);
        when(profileRepository.findByUserId(fixture.user().getId()))
                .thenReturn(Optional.of(fixture.profile()));
        when(documentRepository.findByIdAndProfileId(
                document.getId(), fixture.profile().getId()))
                .thenReturn(Optional.of(document));
        when(documentRepository.save(document)).thenReturn(document);

        GeneratedDocumentResponse response = service().update(
                fixture.user().getId(), document.getId(),
                new UpdateGeneratedDocumentRequest(null, GenerationStatus.FINAL));

        assertThat(response.status()).isEqualTo(GenerationStatus.FINAL);
        assertThat(response.content()).isEqualTo("Generated content");
    }

    @Test
    void updateOfAnotherApplicantsDocumentIsNotFound() {
        Fixture fixture = fixture();
        UUID documentId = UUID.randomUUID();
        when(profileRepository.findByUserId(fixture.user().getId()))
                .thenReturn(Optional.of(fixture.profile()));
        when(documentRepository.findByIdAndProfileId(
                documentId, fixture.profile().getId()))
                .thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> service().update(fixture.user().getId(), documentId,
                        new UpdateGeneratedDocumentRequest("Changed", null)));

        assertThat(exception.getMessage()).isEqualTo("Generated document not found");
        verify(documentRepository, never()).save(any());
    }

    // ---- list -------------------------------------------------------------

    @Test
    void listReturnsOnlyTheCallersRecordsNewestGeneratedFirst() {
        Fixture fixture = fixture();
        GeneratedDocument document = document(fixture, GeneratedDocType.SOP, 1);
        when(profileRepository.findByUserId(fixture.user().getId()))
                .thenReturn(Optional.of(fixture.profile()));
        when(documentRepository.findByProfileId(
                eq(fixture.profile().getId()), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(document)));

        PageResponse<GeneratedDocumentResponse> response =
                service().list(fixture.user().getId(), null, null, 0, 10);

        assertThat(response.content()).singleElement()
                .satisfies(item -> {
                    assertThat(item.id()).isEqualTo(document.getId());
                    assertThat(item.content()).isEqualTo("Generated content");
                });
        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(documentRepository).findByProfileId(
                eq(fixture.profile().getId()), pageable.capture());
        Sort.Order order = pageable.getValue().getSort().getOrderFor("generatedAt");
        assertThat(order).isNotNull();
        assertThat(order.isDescending()).isTrue();
    }

    @Test
    void listFiltersByDocTypeForTheCallersProfile() {
        Fixture fixture = fixture();
        when(profileRepository.findByUserId(fixture.user().getId()))
                .thenReturn(Optional.of(fixture.profile()));
        when(documentRepository.findByProfileIdAndDocType(
                eq(fixture.profile().getId()), eq(GeneratedDocType.COVER_LETTER),
                any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of()));

        PageResponse<GeneratedDocumentResponse> response = service().list(
                fixture.user().getId(), GeneratedDocType.COVER_LETTER, null, 0, 10);

        assertThat(response.content()).isEmpty();
        verify(documentRepository).findByProfileIdAndDocType(
                eq(fixture.profile().getId()), eq(GeneratedDocType.COVER_LETTER),
                any(Pageable.class));
        verify(documentRepository, never()).findByProfileId(any(), any());
    }

    @Test
    void listWithoutAProfileReturnsAnEmptyPage() {
        UUID userId = UUID.randomUUID();
        when(profileRepository.findByUserId(userId)).thenReturn(Optional.empty());

        PageResponse<GeneratedDocumentResponse> response =
                service().list(userId, null, null, 0, 10);

        assertThat(response.content()).isEmpty();
        assertThat(response.totalItems()).isZero();
        verifyNoInteractions(documentRepository);
    }

    @Test
    void listWithAnotherApplicantsApplicationFilterIsNotFound() {
        Fixture fixture = fixture();
        UUID foreignApplicationId = UUID.randomUUID();
        when(profileRepository.findByUserId(fixture.user().getId()))
                .thenReturn(Optional.of(fixture.profile()));
        when(applicationRepository.findByIdAndProfileId(
                foreignApplicationId, fixture.profile().getId()))
                .thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> service().list(fixture.user().getId(), null,
                        foreignApplicationId, 0, 10));

        assertThat(exception.getMessage()).isEqualTo("Application not found");
        verifyNoInteractions(documentRepository);
    }

    // ---- fixtures and helpers --------------------------------------------

    private record Fixture(User user, ApplicantProfile profile, Application application) {
    }

    private static Fixture fixture() {
        UUID userId = UUID.randomUUID();
        User user = new User("applicant@example.com", "hash", Role.APPLICANT);
        ReflectionTestUtils.setField(user, "id", userId);

        ApplicantProfile profile = new ApplicantProfile(user, "Test Applicant");
        ReflectionTestUtils.setField(profile, "id", UUID.randomUUID());
        profile.updateDetails(
                "Test Applicant",
                LocalDate.of(2000, 1, 1),
                "Bangladesh",
                "Bangladesh",
                "+8801700000000",
                "United Kingdom",
                DegreeLevel.MASTER,
                "Computer Science",
                "Fall 2027",
                new BigDecimal("30000.00"),
                "GBP");
        profile.addEducation(new Education("BRAC University", DegreeLevel.BACHELOR,
                "Computer Science", "Bangladesh", LocalDate.of(2018, 1, 1),
                LocalDate.of(2022, 5, 1), new BigDecimal("3.80"),
                new BigDecimal("4.00")));
        profile.addWorkExperience(new WorkExperience("Acme Ltd", "Software Engineer",
                LocalDate.of(2025, 1, 1), null, true, "Built internal tools"));
        profile.addLanguageTest(new LanguageTest(LanguageTestType.IELTS,
                new BigDecimal("7.50"), LocalDate.of(2025, 2, 1),
                LocalDate.of(2027, 2, 1)));

        University university = new University("King's College London",
                "United Kingdom", "London", null, 20, null, true);
        ReflectionTestUtils.setField(university, "id", UUID.randomUUID());
        Program program = new Program(university, "MSc Computer Science",
                DegreeLevel.MASTER, "Computer Science", 12,
                new BigDecimal("30000.00"), "GBP", null, null,
                "September 2027", LocalDate.of(2027, 6, 30));
        ReflectionTestUtils.setField(program, "id", UUID.randomUUID());
        Application application = new Application(profile, university, program, "Fall 2027");
        ReflectionTestUtils.setField(application, "id", UUID.randomUUID());
        return new Fixture(user, profile, application);
    }

    private static GeneratedDocument document(Fixture fixture, GeneratedDocType type,
                                              int version) {
        GeneratedDocument document = new GeneratedDocument(
                fixture.profile(), fixture.application(), type, "{}",
                "Generated content", version, GenerationStatus.DRAFT,
                Instant.now(CLOCK));
        ReflectionTestUtils.setField(document, "id", UUID.randomUUID());
        return document;
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> educationsOf(AiDocumentRequest request) {
        return (List<Map<String, Object>>) request.profile().get("educations");
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> workExperiencesOf(AiDocumentRequest request) {
        return (List<Map<String, Object>>) request.profile().get("workExperiences");
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> languageTestsOf(AiDocumentRequest request) {
        return (List<Map<String, Object>>) request.profile().get("languageTests");
    }
}
